package ru.otus.java.pro.homeworks.homework18.client;

import java.security.Principal;

public class WsPrincipal implements Principal {

    private final String name;

    public WsPrincipal(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }
}
