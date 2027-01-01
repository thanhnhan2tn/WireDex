import SwiftUI

struct CalculatorWidgetView: View {
    @State private var display = "0"
    @State private var storedValue: Double?
    @State private var pendingOp: String?
    @State private var resetNext = false

    private let rows: [[String]] = [
        ["C", "±", "%", "÷"],
        ["7", "8", "9", "×"],
        ["4", "5", "6", "−"],
        ["1", "2", "3", "+"],
        ["0", ".", "="]
    ]

    var body: some View {
        VStack(spacing: 10) {
            Spacer()
            HStack {
                Spacer()
                Text(display)
                    .font(.system(size: 40, weight: .light).monospacedDigit())
                    .foregroundColor(Color(hex: "#F8F0E3"))
                    .lineLimit(1)
                    .minimumScaleFactor(0.4)
            }
            .padding(.horizontal, 8)

            ForEach(rows, id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(row, id: \.self) { key in
                        Button { tap(key) } label: {
                            Text(key)
                                .font(.system(size: 18, weight: .medium))
                                .foregroundColor(isAccent(key) ? Color(hex: "#231E14") : Color(hex: "#F8F0E3"))
                                .frame(maxWidth: key == "0" ? .infinity : .infinity, minHeight: 52)
                                .background(isAccent(key) ? Color(hex: "#F2CB8D") : Color(hex: "#223537"))
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        }
                    }
                }
            }
        }
        .padding(12)
    }

    private func isAccent(_ key: String) -> Bool {
        ["÷", "×", "−", "+", "="].contains(key)
    }

    private func tap(_ key: String) {
        switch key {
        case "C":
            display = "0"
            storedValue = nil
            pendingOp = nil
            resetNext = false
        case "±":
            if let v = Double(display) { display = format(-v) }
        case "%":
            if let v = Double(display) { display = format(v / 100.0) }
        case "÷", "×", "−", "+":
            storedValue = Double(display)
            pendingOp = key
            resetNext = true
        case "=":
            guard let op = pendingOp, let lhs = storedValue, let rhs = Double(display) else { return }
            let result: Double
            switch op {
            case "÷": result = rhs == 0 ? 0 : lhs / rhs
            case "×": result = lhs * rhs
            case "−": result = lhs - rhs
            default: result = lhs + rhs
            }
            display = format(result)
            pendingOp = nil
            resetNext = true
        case ".":
            if resetNext {
                display = "0."
                resetNext = false
            } else if !display.contains(".") {
                display += "."
            }
        default:
            if resetNext || display == "0" {
                display = key
                resetNext = false
            } else {
                display += key
            }
        }
    }

    private func format(_ value: Double) -> String {
        if value.truncatingRemainder(dividingBy: 1) == 0 {
            return String(format: "%.0f", value)
        }
        return String(format: "%.6g", value)
    }
}
