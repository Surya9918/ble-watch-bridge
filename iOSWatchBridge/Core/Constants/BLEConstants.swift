import Foundation
import CoreBluetooth

public enum BLEConstants {
    // Custom iOS discovery service UUID for Wear OS scanning & bonding
    public static let iosDiscoveryServiceUUID = CBUUID(string: "12345678-1234-1234-1234-1234567890AB")
    public static let iosDiscoveryCharacteristicUUID = CBUUID(string: "12345678-1234-1234-1234-1234567890AC")
    
    // Custom Wear OS Sensor GATT Service & Characteristics
    public static let wearSensorServiceUUID = CBUUID(string: "87654321-4321-4321-4321-BA0987654321")
    public static let heartRateCharacteristicUUID = CBUUID(string: "00002A37-0000-1000-8000-00805F9B34FB")
    public static let accelerometerCharacteristicUUID = CBUUID(string: "11223344-5566-7788-9900-AABBCCDDEEFF")
    
    // ANCS System Service and Characteristics
    public static let ancsServiceUUID = CBUUID(string: "7905F431-B5CE-4E99-A40F-4B1E122D00D0")
    public static let notificationSourceUUID = CBUUID(string: "9F300001-1000-1000-8000-00805F9B34FB")
    public static let controlPointUUID = CBUUID(string: "69D69A08-749E-4321-8525-70757826B0C0")
    public static let dataSourceUUID = CBUUID(string: "22E566E7-0A0B-476B-B0FA-08220113D6B7")
}
