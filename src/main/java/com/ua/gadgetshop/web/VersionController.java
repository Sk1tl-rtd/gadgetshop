package com.ua.gadgetshop.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Версія застосунку: після повторного розгортання видно, що на сервері вже новий код. */
@RestController
public class VersionController {

    static final String VERSION = "1.1.0";

    @GetMapping("/api/version")
    public Map<String, String> version() {
        return Map.of("app", "gadgetshop", "version", VERSION);
    }
}
