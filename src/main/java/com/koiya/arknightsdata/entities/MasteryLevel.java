package com.koiya.arknightsdata.entities;

import java.util.List;

public record MasteryLevel(
    String level,
    List<String> grades
){}