package com.clientbusiness.dto;

public record AuthResponse(String message, String token, UserDto user) {}
