**Release:** TODO · **Priority:** Must · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/32)

## Goal

Every user has one shopping list. It collects ingredients from recipes and the meal plan, plus anything else the user needs (e.g. dish soap).

## Ui Drafts

![](../../assets/images/ui-drafts/shopping-list-uidraft.png){ width="150" }

## Features

- [x] One input to add items: known ingredients are listed under "Ingredients", any other text under "Other"
- [x] Optional amount and unit, editable afterwards
- [x] Adding an unchecked item again with the same unit sums the amounts, other units get their own row
- [x] Checking items off: they stay struck through at the bottom of their section until "remove checked items"
- [x] Sorting the ingredients by category
- [x] Adding all ingredients of a recipe
- [ ] Adding the ingredients of the planned week (see [meal prepping](recipe-preparation.md))

## Open questions

- Adding the same week or recipe twice doubles the amounts, because items do not know where they come from. Should they?
- Should units be converted when merging (500 g + 1 kg)?
