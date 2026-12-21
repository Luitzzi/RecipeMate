package de.example.backend.entity.user;

import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.recipe.Cuisine;
import de.example.backend.entity.recipe.Diet;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = UserEntity.tableName)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity {
    public static final String tableName = "users";

    /**
     * Assigned, not generated: the id is the "sub" claim of the Keycloak access token.
     */
    @Id
    @Setter(AccessLevel.NONE)
    private UUID id;

    /**
     * Copied from the "preferred_username" claim of the Keycloak token on every request.
     * Keycloak stays the source of truth, change it there.
     */
    @Nullable
    @Setter(AccessLevel.NONE)
    private String username;

    /**
     * Copied from the "email" claim of the Keycloak token on every request.
     * Keycloak stays the source of truth, change it there.
     */
    @Nullable
    @Setter(AccessLevel.NONE)
    private String email;

    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "createdBy")
    Set<IngredientEntity> ingredients = new HashSet<>();

    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "owner")
    Set<RecipeEntity> recipes = new HashSet<>();

    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "createdBy")
    Set<ImageEntity> images = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Diet diet = Diet.OMNIVORE;

    @Nullable
    @Enumerated(EnumType.STRING)
    private CookingSkill cookingSkill;

    /**
     * If true, the user receives the weekly newsletter with a random recipe.
     */
    @Column(nullable = false)
    private boolean newsletterEnabled = false;

    @Setter(AccessLevel.NONE)
    @ElementCollection
    @CollectionTable(
            name = "user_preferred_cuisines",
            joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "cuisine", nullable = false)
    private Set<Cuisine> preferredCuisines = new HashSet<>();

    @Setter(AccessLevel.NONE)
    @ElementCollection
    @CollectionTable(
            name = "user_allergens",
            joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "allergen", nullable = false)
    private Set<Allergen> allergens = new HashSet<>();

    @Setter(AccessLevel.NONE)
    @ManyToMany
    @JoinTable(
            name = "user_disliked_ingredients",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "ingredient_id"))
    private Set<IngredientEntity> dislikedIngredients = new HashSet<>();

    /**
     * When the user finished or skipped the preferences wizard. null: the wizard is shown on the next visit.
     */
    @Nullable
    @Setter(AccessLevel.NONE)
    private Instant onboardingCompletedAt;

    public UserEntity(UUID id) {
        this.id = id;
    }

    public boolean isOnboardingCompleted() {
        return onboardingCompletedAt != null;
    }

    /**
     * Marks the wizard as done. Keeps the first timestamp if called again.
     */
    public void completeOnboarding(Instant completedAt) {
        if (onboardingCompletedAt == null) {
            onboardingCompletedAt = completedAt;
        }
    }

    /**
     * For seeded users, which have no Keycloak token synced yet. The sync overwrites username and email on login.
     */
    public UserEntity(UUID id, String username, String email) {
        this.id = id;
        this.username = username;
        this.email = email;
    }

    public Set<Cuisine> getPreferredCuisines() {
        return Collections.unmodifiableSet(preferredCuisines);
    }

    public void replacePreferredCuisines(Collection<Cuisine> preferredCuisines) {
        this.preferredCuisines.clear();
        this.preferredCuisines.addAll(preferredCuisines);
    }

    public Set<Allergen> getAllergens() {
        return Collections.unmodifiableSet(allergens);
    }

    public void replaceAllergens(Collection<Allergen> allergens) {
        this.allergens.clear();
        this.allergens.addAll(allergens);
    }

    public Set<IngredientEntity> getDislikedIngredients() {
        return Collections.unmodifiableSet(dislikedIngredients);
    }

    public void replaceDislikedIngredients(Collection<IngredientEntity> dislikedIngredients) {
        this.dislikedIngredients.clear();
        this.dislikedIngredients.addAll(dislikedIngredients);
    }
}
