package com.koiya.arknightsdata.controllers;

import java.util.Map;

import com.koiya.arknightsdata.components.CombineData;
import com.koiya.arknightsdata.entities.Character;

import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.GetMapping;

@RestController
public class CharacterController {

    private final CombineData combineData;

    public CharacterController(CombineData combineData) {
        this.combineData = combineData;
    } 


    @GetMapping("/character")
    public Map<String, Character> getCharacters (){
        return combineData.fetchAndCombineData();
    }
}
