package com.example.study.application.port.inbound;

public record SubmitApplicationCommand(String applicantName, String email) {
}
