import Foundation
import CoreBluetooth
import Combine

public final class CentralManager: NSObject, ObservableObject, CBCentralManagerDelegate, CBPeripheralDelegate {
    @Published public private(set) var isScanning: Bool = false
    @Published public private(set) var isConnected: Bool = false
    @Published public private(set) var connectedPeripheral: CBPeripheral? = nil
    @Published public private(set) var state: CBManagerState = .unknown
    @Published public private(set) var lastError: BLEError? = nil
    
    private var centralManager: CBCentralManager!
    private var targetPeripheral: CBPeripheral?
    private weak var dataStore: SensorDataStore?
    private var autoReconnectTimer: Timer?
    
    public init(dataStore: SensorDataStore? = nil) {
        self.dataStore = dataStore
        super.init()
        self.centralManager = CBCentralManager(delegate: self, queue: nil, options: [CBCentralManagerOptionShowPowerAlertKey: true])
    }
    
    public func startScanning() {
        guard state == .poweredOn else {
            let error = BLEError.bluetoothPoweredOff
            self.lastError = error
            Logger.shared.log("Cannot start scanning: \(error.localizedDescription)", level: .error)
            return
        }
        
        isScanning = true
        dataStore?.isCentralScanning = true
        centralManager.scanForPeripherals(withServices: [BLEConstants.wearSensorServiceUUID], options: [CBCentralManagerScanOptionAllowDuplicatesKey: false])
        Logger.shared.log("CentralManager scanning for Wear OS Sensor Service (\(BLEConstants.wearSensorServiceUUID.uuidString))...", level: .info)
    }
    
    public func stopScanning() {
        centralManager.stopScan()
        isScanning = false
        dataStore?.isCentralScanning = false
        Logger.shared.log("CentralManager stopped scanning.", level: .info)
    }
    
    public func disconnect() {
        if let peripheral = targetPeripheral {
            centralManager.cancelPeripheralConnection(peripheral)
        }
    }
    
    private func scheduleAutoReconnect() {
        autoReconnectTimer?.invalidate()
        autoReconnectTimer = Timer.scheduledTimer(withTimeInterval: 5.0, repeats: true) { [weak self] _ in
            guard let self = self, self.state == .poweredOn, !self.isConnected else { return }
            Logger.shared.log("Attempting auto-reconnection/rescan for Wear OS Sensor Server...", level: .info)
            self.startScanning()
        }
    }
    
    // MARK: - CBCentralManagerDelegate
    
    public func centralManagerDidUpdateState(_ central: CBCentralManager) {
        self.state = central.state
        switch central.state {
        case .poweredOn:
            Logger.shared.log("CentralManager Bluetooth powered ON.", level: .info)
            startScanning()
        case .poweredOff:
            isScanning = false
            isConnected = false
            dataStore?.isCentralScanning = false
            dataStore?.isCentralConnected = false
            lastError = .bluetoothPoweredOff
            Logger.shared.log("CentralManager Bluetooth powered OFF.", level: .warning)
        case .unauthorized:
            lastError = .bluetoothUnauthorized
            Logger.shared.log("CentralManager Bluetooth unauthorized.", level: .error)
        case .unsupported:
            lastError = .bluetoothUnsupported
            Logger.shared.log("CentralManager Bluetooth unsupported.", level: .error)
        default:
            lastError = .bluetoothUnknown
            Logger.shared.log("CentralManager state: \(central.state.rawValue)", level: .debug)
        }
    }
    
    public func centralManager(_ central: CBCentralManager, didDiscover peripheral: CBPeripheral, advertisementData: [String : Any], rssi RSSI: NSNumber) {
        Logger.shared.log("Discovered Wear OS device: \(peripheral.name ?? "Unknown") (RSSI: \(RSSI))", level: .info)
        stopScanning()
        
        targetPeripheral = peripheral
        targetPeripheral?.delegate = self
        centralManager.connect(peripheral, options: nil)
    }
    
    public func centralManager(_ central: CBCentralManager, didConnect peripheral: CBPeripheral) {
        isConnected = true
        dataStore?.isCentralConnected = true
        dataStore?.connectedPeripheralName = peripheral.name ?? "Galaxy Watch FE"
        autoReconnectTimer?.invalidate()
        
        Logger.shared.log("Connected to Wear OS Sensor Server: \(peripheral.name ?? "Unknown")", level: .info)
        peripheral.discoverServices([BLEConstants.wearSensorServiceUUID])
    }
    
    public func centralManager(_ central: CBCentralManager, didFailToConnect peripheral: CBPeripheral, error: Error?) {
        isConnected = false
        dataStore?.isCentralConnected = false
        let msg = error?.localizedDescription ?? "Unknown connection error"
        Logger.shared.log("Failed to connect to peripheral: \(msg)", level: .error)
        scheduleAutoReconnect()
    }
    
    public func centralManager(_ central: CBCentralManager, didDisconnectPeripheral peripheral: CBPeripheral, error: Error?) {
        isConnected = false
        dataStore?.isCentralConnected = false
        dataStore?.connectedPeripheralName = nil
        targetPeripheral = nil
        
        let reason = error?.localizedDescription ?? "Normal disconnection"
        Logger.shared.log("Disconnected from Wear OS device: \(reason)", level: .warning)
        scheduleAutoReconnect()
    }
    
    // MARK: - CBPeripheralDelegate
    
    public func peripheral(_ peripheral: CBPeripheral, didDiscoverServices error: Error?) {
        if let error = error {
            Logger.shared.log("Service discovery error: \(error.localizedDescription)", level: .error)
            return
        }
        
        guard let services = peripheral.services else { return }
        for service in services where service.uuid == BLEConstants.wearSensorServiceUUID {
            Logger.shared.log("Discovered Wear Sensor Service. Discovering characteristics...", level: .info)
            peripheral.discoverCharacteristics([BLEConstants.heartRateCharacteristicUUID, BLEConstants.accelerometerCharacteristicUUID], for: service)
        }
    }
    
    public func peripheral(_ peripheral: CBPeripheral, didDiscoverCharacteristicsFor service: CBService, error: Error?) {
        if let error = error {
            Logger.shared.log("Characteristic discovery error: \(error.localizedDescription)", level: .error)
            return
        }
        
        guard let characteristics = service.characteristics else { return }
        for characteristic in characteristics {
            if characteristic.uuid == BLEConstants.heartRateCharacteristicUUID ||
               characteristic.uuid == BLEConstants.accelerometerCharacteristicUUID {
                peripheral.setNotifyValue(true, for: characteristic)
                Logger.shared.log("Subscribed to characteristic notifications: \(characteristic.uuid.uuidString)", level: .info)
            }
        }
    }
    
    public func peripheral(_ peripheral: CBPeripheral, didUpdateValueFor characteristic: CBCharacteristic, error: Error?) {
        if let error = error {
            Logger.shared.log("Error updating characteristic value: \(error.localizedDescription)", level: .error)
            return
        }
        
        guard let data = characteristic.value else { return }
        
        if characteristic.uuid == BLEConstants.heartRateCharacteristicUUID {
            parseHeartRateData(data)
        } else if characteristic.uuid == BLEConstants.accelerometerCharacteristicUUID {
            parseAccelerometerData(data)
        }
    }
    
    private func parseHeartRateData(_ data: Data) {
        guard !data.isEmpty else { return }
        let bytes = [UInt8](data)
        let flags = bytes[0]
        let is16Bit = (flags & 0x01) != 0
        
        var bpm = 0
        if is16Bit && bytes.count >= 3 {
            bpm = Int(bytes[1]) | (Int(bytes[2]) << 8)
        } else if bytes.count >= 2 {
            bpm = Int(bytes[1])
        }
        
        dataStore?.updateHeartRate(bpm)
        Logger.shared.log("Received Heart Rate stream: \(bpm) BPM", level: .debug)
    }
    
    private func parseAccelerometerData(_ data: Data) {
        guard data.count >= 12 else { return }
        let x = data.withUnsafeBytes { $0.load(fromByteOffset: 0, as: Float32.self) }
        let y = data.withUnsafeBytes { $0.load(fromByteOffset: 4, as: Float32.self) }
        let z = data.withUnsafeBytes { $0.load(fromByteOffset: 8, as: Float32.self) }
        
        dataStore?.updateAccelerometer(x: Double(x), y: Double(y), z: Double(z))
        Logger.shared.log("Received Accelerometer stream: X=\(String(format: \"%.2f\", x)), Y=\(String(format: \"%.2f\", y)), Z=\(String(format: \"%.2f\", z))", level: .debug)
    }
}
