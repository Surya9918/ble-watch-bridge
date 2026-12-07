import SwiftUI

public struct TelemetryDashboardView: View {
    @ObservedObject var dataStore: SensorDataStore
    
    public var body: some View {
        VStack(spacing: 16) {
            // Heart Rate Gauge Card
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Image(systemName: "heart.fill")
                        .foregroundColor(.red)
                        .font(.title2)
                    Text("Heart Rate")
                        .font(.headline)
                    Spacer()
                    Text("\(dataStore.currentHeartRate) BPM")
                        .font(.system(size: 28, weight: .bold, design: .rounded))
                        .foregroundColor(dataStore.currentHeartRate > 0 ? .red : .gray)
                }
                
                if !dataStore.heartRateHistory.isEmpty {
                    HStack(alignment: .bottom, spacing: 4) {
                        ForEach(dataStore.heartRateHistory) { reading in
                            RoundedRectangle(cornerRadius: 2)
                                .fill(Color.red.opacity(0.7))
                                .frame(height: CGFloat(min(max(reading.bpm, 40), 180) - 30) * 0.6)
                        }
                    }
                    .frame(height: 60)
                    .padding(.top, 8)
                }
            }
            .padding()
            .background(Color(UIColor.secondarySystemBackground))
            .cornerRadius(12)
            
            // Accelerometer Card
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Image(systemName: "gyroscope")
                        .foregroundColor(.orange)
                        .font(.title2)
                    Text("3-Axis Accelerometer")
                        .font(.headline)
                    Spacer()
                }
                
                HStack(spacing: 16) {
                    AxisView(label: "X", value: dataStore.currentAccelerometer.x, color: .red)
                    AxisView(label: "Y", value: dataStore.currentAccelerometer.y, color: .green)
                    AxisView(label: "Z", value: dataStore.currentAccelerometer.z, color: .blue)
                }
                .padding(.top, 4)
            }
            .padding()
            .background(Color(UIColor.secondarySystemBackground))
            .cornerRadius(12)
        }
    }
}

struct AxisView: View {
    let label: String
    let value: Double
    let color: Color
    
    var body: some View {
        VStack {
            Text(label)
                .font(.caption)
                .bold()
                .foregroundColor(color)
            Text(String(format: "%.2f", value))
                .font(.system(.body, design: .monospaced))
                .bold()
        }
        .frame(maxWidth: .infinity)
        .padding(8)
        .background(color.opacity(0.1))
        .cornerRadius(8)
    }
}
