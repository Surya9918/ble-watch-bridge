import Foundation
import Combine

public enum LogLevel: String, Codable {
    case debug = "DEBUG"
    case info = "INFO"
    case warning = "WARN"
    case error = "ERROR"
}

public struct LogEntry: Identifiable {
    public let id = UUID()
    public let timestamp: Date
    public let level: LogLevel
    public let message: String
    
    public var formattedTimestamp: String {
        let formatter = DateFormatter()
        formatter.dateFormat = "HH:mm:ss.SSS"
        return formatter.string(from: timestamp)
    }
}

public final class Logger: ObservableObject {
    public static let shared = Logger()
    
    @Published public private(set) var logs: [LogEntry] = []
    private let queue = DispatchQueue(label: "com.ioswatchbridge.logger", qos: .utility)
    private let maxLogCount = 500
    
    private init() {}
    
    public func log(_ message: String, level: LogLevel = .info) {
        let entry = LogEntry(timestamp: Date(), level: level, message: message)
        queue.async { [weak self] in
            guard let self = self else { return }
            DispatchQueue.main.async {
                self.logs.append(entry)
                if self.logs.count > self.maxLogCount {
                    self.logs.removeFirst(self.logs.count - self.maxLogCount)
                }
            }
        }
        print("[\(entry.formattedTimestamp)] [\(level.rawValue)] \(message)")
    }
    
    public func clear() {
        DispatchQueue.main.async {
            self.logs.removeAll()
        }
    }
}
