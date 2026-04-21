package com.example.rural_education_platform.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordUtil {
    public static final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();

    public static String encode(String password){
        return encoder.encode(password);
    }

    public static Boolean matches(String rawPassword,String encodedPassword){
        return encoder.matches(rawPassword,encodedPassword);
    }
}
