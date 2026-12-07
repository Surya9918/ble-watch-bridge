import Foundation
import Combine

public final class SensorDataStore: ObservableObject {
    @Published public var isPeripheralAdvertising: Bool = false
    @Published public var isCentralScanning: Bool = false
    @Published public var isCentralConnected: Bool = false
    @Published public var connectedPeripheralName: String? = nil
    
    @Published public var currentHeartRate: Int = 0
    @Published public var heartRateHistory: [HeartRateReading] = []
    
    @Published public var currentAccelerometer: AccelerometerReading = AccelerometerReading(x: 0, y: 0, z: 0)
    @Published public var accelerometerHistory: [AccelerometerReading] = []
    
    @Published public var lastErrorMessage: String? = nil
    
    private let maxHistoryCount = 50
    
    public init() {}
    
    public func updateHeartRate(_ bpm: Int) {
        DispatchQueue.main.async {
            self.currentHeartRate = bpm
            let reading = HeartRateReading(bpm: bpm)
            self.heartRateHistory.append(reading)
            if self.heartRateHistory.count > self.maxHistoryCount {
                self.heartRateHistory.removeFirst()
            }
        }
    }
    
    public func updateAccelerometer(x: Double, y: Double, z: Double) {
        DispatchQueue.main.async {
            let reading = AccelerometerReading(x: x, y: y, z: z)
            self.currentAccelerometer = reading
            self.accelerometerHistory.append(reading)
            if self.accelerometerHistory.count > self.maxHistoryCount {
                self.accelerometerHistory.removeFirst()
            }
        }
    }
}
