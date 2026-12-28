package com.example.attach;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class Shop {

    public static void main(String[] args) throws Exception {
        System.out.println(new Checkout().total());
        System.out.println("--- waiting for the agent ---");
        new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)).readLine();
        System.out.println(new Checkout().total());
    }
}
