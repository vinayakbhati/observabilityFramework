package com.example.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DemoController {

    private final ProductService products;

    public DemoController(ProductService products) {
        this.products = products;
    }

    @GetMapping("/products/{id}")
    public String product(@PathVariable("id") String id) {
        return products.describe(id);
    }

    /** Plays the part of a second service. */
    @GetMapping("/stock/{id}")
    public String stock(@PathVariable("id") String id) throws InterruptedException {
        Thread.sleep(200);
        return "7 in stock";
    }
}
