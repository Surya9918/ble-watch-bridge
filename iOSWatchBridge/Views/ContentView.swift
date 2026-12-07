import SwiftUI

public struct ContentView: View {
    @StateObject private var dataStore = SensorDataStore()
    @StateObject private var peripheralManager: PeripheralManager
    @StateObject private var centralManager: CentralManager
    
    public init() {
        let store = SensorDataStore()
        _dataStore = StateObject(wrappedValue: store)
        _peripheralManager = StateObject(wrappedValue: PeripheralManager(dataStore: store))
        _centralManager = StateObject(wrappedValue: CentralManager(dataStore: store))
    }
    
    public var body: some View {
        NavigationView {
            ScrollView {
                VStack(spacing: 20) {
                    ConnectionStatusCard(dataStore: dataStore)
                    
                    TelemetryDashboardView(dataStore: dataStore)
                    
                    NavigationLink(destination: LogsView()) {
                        HStack {
                            Image(systemName: "terminal.fill")
                            Text("View Debug Logs")
                                .bold()
                            Spacer()
                            Image(systemName: "chevron.right")
                        }
                        .padding()
                        .background(Color.blue)
                        .foregroundColor(.white)
                        .cornerRadius(10)
                    }
                }
                .padding()
            }
            .navigationTitle("iOS Watch Bridge")
        }
    }
}
