package com.albertstack.aichat.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class MathTool {

    @Tool(description = "计算数学表达式。支持加减乘除、幂运算、取余等。当需要精确计算时使用此工具")
    public String calculate(
            @ToolParam(description = "数学表达式，例如 (3 + 5) * 2、2^10、100 % 7")
            String expression) {
        try {
            Object result = new javax.script.ScriptEngineManager()
                    .getEngineByName("js")
                    .eval(expression);
            return expression + " = " + result;
        } catch (Exception e) {
            return "计算失败: " + e.getMessage();
        }
    }
}
