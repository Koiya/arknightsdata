package com.koiya.arknightsdata.entities;

import java.util.List;

public record Character(
    String name,
    List<Skill> skills,
    String rarity,
    String profession,
    String summary
) {}


