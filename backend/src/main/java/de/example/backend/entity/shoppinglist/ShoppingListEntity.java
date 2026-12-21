package de.example.backend.entity.shoppinglist;

import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.Unit;
import de.example.backend.entity.user.UserEntity;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

@Entity
@Table(name = ShoppingListEntity.tableName)
@Getter
@Setter
@NoArgsConstructor
public class ShoppingListEntity implements OwnedEntity {
    public static final String tableName = "shopping_list";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", unique = true)
    private UserEntity owner;

    @Setter(AccessLevel.NONE)
    @OneToMany(
            mappedBy = "shoppingList",
            cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ShoppingListItemEntity> items = new ArrayList<>();

    public ShoppingListEntity(UserEntity owner) {
        this.owner = owner;
    }

    public List<ShoppingListItemEntity> getItems() {
        return Collections.unmodifiableList(items);
    }

    /**
     * Adds the ingredient, or increases the amount if it is already on the list
     * unchecked and with the same unit.
     */
    public void addIngredientItem(IngredientEntity ingredient, @Nullable BigDecimal amount, @Nullable Unit unit) {
        addOrMerge(new ShoppingListItemEntity(this, ingredient, null, amount, unit));
    }

    /**
     * Like {@link #addIngredientItem}, the name is compared case-insensitive.
     */
    public void addFreeTextItem(String name, @Nullable BigDecimal amount, @Nullable Unit unit) {
        addOrMerge(new ShoppingListItemEntity(this, null, name.trim(), amount, unit));
    }

    private void addOrMerge(ShoppingListItemEntity newItem) {
        items.stream()
                .filter(item -> item.canMerge(newItem))
                .findFirst()
                .ifPresentOrElse(
                        item -> item.addAmount(newItem.getAmount()),
                        () -> {
                            items.add(newItem);
                            reindex(items, ShoppingListItemEntity::setPosition);
                        });
    }

    public Optional<ShoppingListItemEntity> findItem(Long itemId) {
        return items.stream()
                .filter(item -> itemId.equals(item.getId()))
                .findFirst();
    }

    public void removeItem(ShoppingListItemEntity item) {
        if (items.remove(item))
            reindex(items, ShoppingListItemEntity::setPosition);
    }

    public void removeCheckedItems() {
        if (items.removeIf(ShoppingListItemEntity::isChecked))
            reindex(items, ShoppingListItemEntity::setPosition);
    }

    @Override
    public String getEntityName() {
        return "Shopping list";
    }

    private <T> void reindex(List<T> list, BiConsumer<T, Integer> setPosition) {
        for (int i = 0; i < list.size(); i++) {
            T element = list.get(i);
            setPosition.accept(element, i);
        }
    }
}
