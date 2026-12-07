import SwiftUI

public struct LogsView: View {
    @ObservedObject var logger = Logger.shared
    
    public var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Text("Live BLE Activity Logs")
                    .font(.headline)
                Spacer()
                Button(action: { logger.clear() }) {
                    Image(systemName: "trash")
                        .foregroundColor(.red)
                }
            }
            .padding()
            .background(Color(UIColor.tertiarySystemBackground))
            
            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 6) {
                        ForEach(logger.logs) { entry in
                            HStack(alignment: .top, spacing: 6) {
                                Text(entry.formattedTimestamp)
                                    .font(.system(size: 10, design: .monospaced))
                                    .foregroundColor(.secondary)
                                
                                Text("[\(entry.level.rawValue)]")
                                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                                    .foregroundColor(colorForLevel(entry.level))
                                
                                Text(entry.message)
                                    .font(.system(size: 11, design: .monospaced))
                                    .foregroundColor(.primary)
                            }
                            .id(entry.id)
                        }
                    }
                    .padding()
                }
                .onChange(of: logger.logs.count) { _ in
                    if let lastLog = logger.logs.last {
                        withAnimation {
                            proxy.scrollTo(lastLog.id, anchor: .bottom)
                        }
                    }
                }
            }
        }
    }
    
    private func colorForLevel(_ level: LogLevel) -> Color {
        switch level {
        case .debug: return .gray
        case .info: return .blue
        case .warning: return .orange
        case .error: return .red
        }
    }
}
