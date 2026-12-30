package com.example.demo;

import org.springframework.stereotype.Service;

@Service
public class ProductService {

    private final StockClient stock;

    public ProductService(StockClient stock) {
        this.stock = stock;
    }

    public String describe(String id) {
        return "Product " + id + ": " + stock.getStock(id);
    }
}
