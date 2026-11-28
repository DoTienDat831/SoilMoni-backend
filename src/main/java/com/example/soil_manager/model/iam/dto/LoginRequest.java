package com.example.soil_manager.model.iam.dto;
// data transfer object, nhận request frontend, trả dữ liệu backend về frontend

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank; // chuỗi không được null

public record LoginRequest (
    @NotBlank // not null
    @Email // đúng định dạng
    String email,

    @NotBlank
    String password
){}
