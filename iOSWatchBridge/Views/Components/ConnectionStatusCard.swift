import SwiftUI

public struct ConnectionStatusCard: View {
    @ObservedObject var dataStore: SensorDataStore
    
    public var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("BLE Bridge Status")
                .font(.headline)
                .foregroundColor(.primary)
            
            Divider()
            
            HStack {
                StatusIndicator(
                    title: "iOS Discovery Server",
                    subtitle: dataStore.isPeripheralAdvertising ? "Advertising Custom UUID" : "Stopped",
                    isActive: dataStore.isPeripheralAdvertising
                )
                
                Spacer()
                
                StatusIndicator(
                    title: "Wear OS Central Scan",
                    subtitle: dataStore.isCentralScanning ? "Scanning..." : (dataStore.isCentralConnected ? "Connected" : "Idle"),
                    isActive: dataStore.isCentralConnected
                )
            }
            
            if let name = dataStore.connectedPeripheralName {
                HStack {
                    Image(systemName: "applewatch")
                        .foregroundColor(.blue)
                    Text("Target Device: \(name)")
                        .font(.subheadline)
                        .bold()
                }
                .padding(.top, 4)
            }
        }
        .padding()
        .background(Color(UIColor.secondarySystemBackground))
        .cornerRadius(12)
    }
}

struct StatusIndicator: View {
    let title: String
    let subtitle: String
    let isActive: Bool
    
    var body: some View {
        HStack(spacing: 8) {
            Circle()
                .fill(isActive ? Color.green : Color.red)
                .frame(width: 10, height: 10)
            
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.caption)
                    .foregroundColor(.secondary)
                Text(subtitle)
                    .font(.footnote)
                    .bold()
            }
        }
    }
}
