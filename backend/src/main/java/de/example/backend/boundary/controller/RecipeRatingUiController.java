package de.example.backend.boundary.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.example.backend.service.RecipeRatingService;

@RestController
@RequestMapping("/api/recipies/{recipeId}/ratings")
public class RecipeRatingUiController {

    RecipeRatingService recipeRatingService;

}
