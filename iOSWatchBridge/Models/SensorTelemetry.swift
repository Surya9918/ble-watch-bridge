import Foundation

public struct HeartRateReading: Identifiable, Codable {
    public let id: UUID
    public let bpm: Int
    public let timestamp: Date
    
    public init(id: UUID = UUID(), bpm: Int, timestamp: Date = Date()) {
        self.id = id
        self.bpm = bpm
        self.timestamp = timestamp
    }
}

public struct AccelerometerReading: Identifiable, Codable {
    public let id: UUID
    public let x: Double
    public let y: Double
    public let z: Double
    public let timestamp: Date
    
    public init(id: UUID = UUID(), x: Double, y: Double, z: Double, timestamp: Date = Date()) {
        self.id = id
        self.x = x
        self.y = y
        self.z = z
        self.timestamp = timestamp
    }
}

public struct SensorTelemetry: Identifiable, Codable {
    public let id: UUID
    public let heartRate: HeartRateReading?
    public let accelerometer: AccelerometerReading?
    public let timestamp: Date
    
    public init(id: UUID = UUID(), heartRate: HeartRateReading?, accelerometer: AccelerometerReading?, timestamp: Date = Date()) {
        self.id = id
        self.heartRate = heartRate
        self.accelerometer = accelerometer
        self.timestamp = timestamp
    }
}
