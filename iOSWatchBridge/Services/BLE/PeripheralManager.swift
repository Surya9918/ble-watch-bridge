import Foundation
import CoreBluetooth
import Combine

public final class PeripheralManager: NSObject, ObservableObject, CBPeripheralManagerDelegate {
    @Published public private(set) var isAdvertising: Bool = false
    @Published public private(set) var state: CBManagerState = .unknown
    @Published public private(set) var lastError: BLEError? = nil
    
    private var peripheralManager: CBPeripheralManager!
    private var discoveryService: CBMutableService?
    private var discoveryCharacteristic: CBMutableCharacteristic?
    private weak var dataStore: SensorDataStore?
    
    public init(dataStore: SensorDataStore? = nil) {
        self.dataStore = dataStore
        super.init()
        self.peripheralManager = CBPeripheralManager(delegate: self, queue: nil, options: [CBPeripheralManagerOptionShowPowerAlertKey: true])
    }
    
    public func startAdvertising() {
        guard state == .poweredOn else {
            let error = BLEError.bluetoothPoweredOff
            self.lastError = error
            Logger.shared.log("Cannot start advertising: \(error.localizedDescription)", level: .error)
            return
        }
        
        setupServicesIfNeeded()
        
        let advertisementData: [String: Any] = [
            CBAdvertisementDataServiceUUIDsKey: [BLEConstants.iosDiscoveryServiceUUID],
            CBAdvertisementDataLocalNameKey: "iOS-ANCS-Bridge"
        ]
        
        peripheralManager.startAdvertising(advertisementData)
        Logger.shared.log("PeripheralManager started advertising iOS discovery UUID (\(BLEConstants.iosDiscoveryServiceUUID.uuidString))", level: .info)
    }
    
    public func stopAdvertising() {
        peripheralManager.stopAdvertising()
        isAdvertising = false
        dataStore?.isPeripheralAdvertising = false
        Logger.shared.log("PeripheralManager stopped advertising.", level: .info)
    }
    
    private func setupServicesIfNeeded() {
        guard discoveryService == nil else { return }
        
        let char = CBMutableCharacteristic(
            type: BLEConstants.iosDiscoveryCharacteristicUUID,
            properties: [.read, .notify],
            value: nil,
            permissions: [.readable]
        )
        
        let service = CBMutableService(type: BLEConstants.iosDiscoveryServiceUUID, primary: true)
        service.characteristics = [char]
        
        self.discoveryCharacteristic = char
        self.discoveryService = service
        
        peripheralManager.removeAllServices()
        peripheralManager.add(service)
    }
    
    // MARK: - CBPeripheralManagerDelegate
    
    public func peripheralManagerDidUpdateState(_ peripheral: CBPeripheralManager) {
        self.state = peripheral.state
        switch peripheral.state {
        case .poweredOn:
            Logger.shared.log("PeripheralManager Bluetooth powered ON.", level: .info)
            startAdvertising()
        case .poweredOff:
            isAdvertising = false
            dataStore?.isPeripheralAdvertising = false
            lastError = .bluetoothPoweredOff
            Logger.shared.log("PeripheralManager Bluetooth powered OFF.", level: .warning)
        case .unauthorized:
            lastError = .bluetoothUnauthorized
            Logger.shared.log("PeripheralManager Bluetooth unauthorized.", level: .error)
        case .unsupported:
            lastError = .bluetoothUnsupported
            Logger.shared.log("PeripheralManager Bluetooth unsupported.", level: .error)
        default:
            lastError = .bluetoothUnknown
            Logger.shared.log("PeripheralManager Bluetooth state: \(peripheral.state.rawValue)", level: .debug)
        }
    }
    
    public func peripheralManager(_ peripheral: CBPeripheralManager, didAdd service: CBService, error: Error?) {
        if let error = error {
            Logger.shared.log("Failed to add service: \(error.localizedDescription)", level: .error)
        } else {
            Logger.shared.log("Successfully added GATT Service: \(service.uuid.uuidString)", level: .info)
        }
    }
    
    public func peripheralManagerDidStartAdvertising(_ peripheral: CBPeripheralManager, error: Error?) {
        if let error = error {
            isAdvertising = false
            dataStore?.isPeripheralAdvertising = false
            Logger.shared.log("PeripheralManager start advertising failed: \(error.localizedDescription)", level: .error)
        } else {
            isAdvertising = true
            dataStore?.isPeripheralAdvertising = true
            Logger.shared.log("PeripheralManager actively advertising iOS-ANCS-Bridge.", level: .info)
        }
    }
    
    public func peripheralManager(_ peripheral: CBPeripheralManager, didReceiveRead request: CBATTRequest) {
        guard request.characteristic.uuid == BLEConstants.iosDiscoveryCharacteristicUUID else {
            peripheralManager.respond(to: request, withResult: .attributeNotFound)
            return
        }
        
        request.value = "ANCS-Ready".data(using: .utf8)
        peripheralManager.respond(to: request, withResult: .success)
        Logger.shared.log("Responded to GATT read request on discovery characteristic.", level: .debug)
    }
}
