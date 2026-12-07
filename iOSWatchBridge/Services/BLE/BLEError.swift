import Foundation

public enum BLEError: LocalizedError, Equatable {
    case bluetoothPoweredOff
    case bluetoothUnauthorized
    case bluetoothUnsupported
    case bluetoothUnknown
    case peripheralNotConnected
    case serviceNotFound
    case characteristicNotFound
    case discoveryFailed(String)
    case readFailed(String)
    case writeFailed(String)
    
    public var errorDescription: String? {
        switch self {
        case .bluetoothPoweredOff:
            return "Bluetooth is powered off. Please turn on Bluetooth in Settings."
        case .bluetoothUnauthorized:
            return "Bluetooth authorization denied. Please grant Bluetooth permissions."
        case .bluetoothUnsupported:
            return "Bluetooth Low Energy is not supported on this device."
        case .bluetoothUnknown:
            return "Bluetooth status is unknown or resetting."
        case .peripheralNotConnected:
            return "Wear OS watch is not connected."
        case .serviceNotFound:
            return "Required GATT service was not found on the device."
        case .characteristicNotFound:
            return "Required GATT characteristic was not found."
        case .discoveryFailed(let msg):
            return "BLE Discovery failed: \(msg)"
        case .readFailed(let msg):
            return "BLE Read failed: \(msg)"
        case .writeFailed(let msg):
            return "BLE Write failed: \(msg)"
        }
    }
}
