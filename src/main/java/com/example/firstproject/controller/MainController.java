package com.example.firstproject.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Controller
public class MainController {

    // --- Главная страница ---
    @GetMapping("/")
    public String index() {
        return "index";
    }

    // --- Калькулятор ---
    @GetMapping("/calculator")
    public String calculatorForm() {
        return "calculator";
    }

    // Обработка POST-запроса калькулятора. Используем @RequestParam.
    // После вычисления делаем редирект на страницу с ответом.
    @PostMapping("/calculator")
    public String calculatorSubmit(
            @RequestParam("a") String aStr,
            @RequestParam("b") String bStr,
            @RequestParam("op") String op,
            RedirectAttributes redirectAttributes
    ) {
        double a, b;
        try {
            a = Double.parseDouble(aStr);
            b = Double.parseDouble(bStr);
        } catch (NumberFormatException e) {
            redirectAttributes.addFlashAttribute("error", "Неправильный формат числа.");
            return "redirect:/calculator/result";
        }

        Double result;
        String operationDisplay;
        switch (op) {
            case "add":
                result = a + b; operationDisplay = a + " + " + b;
                break;
            case "sub":
                result = a - b; operationDisplay = a + " - " + b;
                break;
            case "mul":
                result = a * b; operationDisplay = a + " × " + b;
                break;
            case "div":
                if (b == 0) {
                    redirectAttributes.addFlashAttribute("error", "Деление на ноль невозможно.");
                    return "redirect:/calculator/result";
                }
                result = a / b; operationDisplay = a + " ÷ " + b;
                break;
            default:
                redirectAttributes.addFlashAttribute("error", "Неизвестная операция.");
                return "redirect:/calculator/result";
        }

        // округлим результат до 6 знаков, чтобы красиво показывать
        BigDecimal bd = BigDecimal.valueOf(result).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
        String resultStr = bd.toPlainString();

        // Передаём данные через RedirectAttributes (flash attributes)
        redirectAttributes.addFlashAttribute("result", resultStr);
        redirectAttributes.addFlashAttribute("operation", operationDisplay);

        // Редирект на страницу с ответом
        return "redirect:/calculator/result";
    }

    // Страница с ответом (GET). Показывает либо результат, либо сообщение об ошибке.
    @GetMapping("/calculator/result")
    public String calculatorResult() {
        return "calculator_result";
    }

    // --- Конвертер валют ---
    private static final Map<String, Double> RATES_TO_USD;
    static {
        // базовые коэффициенты: 1 unit -> USD
        Map<String, Double> m = new HashMap<>();
        m.put("USD", 1.0);
        m.put("EUR", 1.10); // 1 EUR = 1.10 USD (примерные статичные курсы)
        m.put("RUB", 0.013); // 1 RUB = 0.013 USD
        m.put("GBP", 1.25);
        m.put("JPY", 0.0069);
        RATES_TO_USD = Collections.unmodifiableMap(m);
    }

    @GetMapping("/converter")
    public String converterForm(Model model) {
        List<String> currencies = new ArrayList<>(RATES_TO_USD.keySet());
        Collections.sort(currencies);
        model.addAttribute("currencies", currencies);
        return "converter";
    }

    @PostMapping("/converter")
    public String converterSubmit(
            @RequestParam("from") String from,
            @RequestParam("to") String to,
            @RequestParam("amount") String amountStr,
            Model model
    ) {
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            model.addAttribute("error", "Неверный формат суммы.");
            model.addAttribute("currencies", sortedCurrencies());
            return "converter";
        }

        if (!RATES_TO_USD.containsKey(from) || !RATES_TO_USD.containsKey(to)) {
            model.addAttribute("error", "Неизвестная валюта.");
            model.addAttribute("currencies", sortedCurrencies());
            return "converter";
        }

        // конвертация: сначала в USD, затем в целевую валюту
        double inUsd = amount * RATES_TO_USD.get(from);
        double result = inUsd / RATES_TO_USD.get(to);

        BigDecimal bd = BigDecimal.valueOf(result).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("amount", amount);
        model.addAttribute("result", bd.toPlainString());
        model.addAttribute("currencies", sortedCurrencies());
        return "converter_result";
    }

    private List<String> sortedCurrencies() {
        List<String> currencies = new ArrayList<>(RATES_TO_USD.keySet());
        Collections.sort(currencies);
        return currencies;
    }
}