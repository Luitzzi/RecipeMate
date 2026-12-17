package de.example.backend.boundary.dto.shoppinglist;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ShoppingListUiDTO {

    private List<ShoppingListItemUiDTO> items = new ArrayList<>();
}
