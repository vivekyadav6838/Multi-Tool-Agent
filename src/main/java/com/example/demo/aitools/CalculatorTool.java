
package com.example.demo.aitools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import javax.swing.plaf.synth.SynthScrollBarUI;

@Component
public class CalculatorTool {

    @Tool(description = "Perfoms arithmatics opertion such as add, sub, mod, div")
    public double calculate(

            @ToolParam(description = " Operations: add,multiply,division,sum ,mod")
            String operation,
            @ToolParam(description = "this is first number or operand")
            double a,
            @ToolParam(description = "This is second operand")
            double b) {
        System.out.println("Calculator tool called");

        switch (operation.toLowerCase()) {

            case "add":
            case "addition":
                return a + b;

            case "subtract":
            case "subtraction":
                return a - b;

            case "multiply":
            case "multiplication":
                return a * b;

            case "divide":
            case "division":
                if (b == 0) {
                    throw new ArithmeticException("Division by zero is not allowed");
                }
                return a / b;

            default:
                throw new IllegalArgumentException("Invalid operation: " + operation);
        }
    }
}
