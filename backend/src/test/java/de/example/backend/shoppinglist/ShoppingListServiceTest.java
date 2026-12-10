package de.example.backend.shoppinglist;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.boundary.dto.shoppinglist.ShoppingListItemUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.Unit;
import de.example.backend.entity.shoppinglist.ShoppingListItemEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.recipe.DataSchemaTestUtils;
import de.example.backend.repository.ShoppingListRepository;
import de.example.backend.service.IngredientService;
import de.example.backend.service.ShoppingListService;
import de.example.backend.service.exception.NoAccessException;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.exception.shoppinglist.InvalidShoppingListItemException;
import jakarta.annotation.Nullable;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
public class ShoppingListServiceTest {

    @Autowired
    private ShoppingListService shoppingListService;

    @Autowired
    private IngredientService ingredientService;

    @Autowired
    private ShoppingListRepository shoppingListRepository;

    @Autowired
    private DataSchemaTestUtils dataSchemaTestUtils;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;

    private UserEntity owner;
    private UserEntity otherUser;

    private IngredientEntity spaghetti; // Standing data
    private IngredientEntity ownCustom;
    private IngredientEntity foreignCustom;

    @BeforeEach
    void setUp() {
        owner = createUser();
        otherUser = createUser();
        spaghetti = ingredient("Spaghetti", null);
        ownCustom = ingredient("Own saffron", owner);
        foreignCustom = ingredient("Foreign truffle", otherUser);
        ingredientService.createAll(List.of(spaghetti, ownCustom, foreignCustom));
        dataSchemaTestUtils.flushAndClear();
    }

    // ---------- get ----------

    @Test
    void get_withoutList_returnsEmptyAndCreatesNothing() {
        assertThat(getItems(owner)).isEmpty();
        assertThat(shoppingListRepository.findByOwner(owner)).isEmpty();
    }

    @Test
    void get_returnsOnlyOwnItems() {
        add(otherUser, freeText("Spüli", null, null));

        assertThat(getItems(owner)).isEmpty();
    }

    // ---------- add ----------

    @Test
    void addItems_addsIngredientsAndFreeTextInOrder() {
        List<ShoppingListItemUiDTO> returned = add(owner,
                ingredientItem(spaghetti, "500", Unit.GRAM),
                ingredientItem(ownCustom, null, Unit.TO_TASTE),
                freeText(" Spüli ", null, null));

        assertThat(returned).hasSize(3).allSatisfy(item -> {
            assertThat(item.getId()).isNotNull();
            assertThat(item.isChecked()).isFalse();
        });

        List<ShoppingListItemUiDTO> items = getItems(owner);
        assertThat(items).extracting(ShoppingListItemUiDTO::getId)
                .containsExactlyElementsOf(returned.stream().map(ShoppingListItemUiDTO::getId).toList());
        assertThat(items.get(0).getIngredient().getId()).isEqualTo(spaghetti.getId());
        assertThat(items.get(0).getName()).isNull();
        assertThat(items.get(0).getAmount()).isEqualByComparingTo("500");
        assertThat(items.get(0).getUnit()).isEqualTo(Unit.GRAM);
        assertThat(items.get(1).getIngredient().getName()).isEqualTo("Own saffron");
        assertThat(items.get(2).getIngredient()).isNull();
        assertThat(items.get(2).getName()).isEqualTo("Spüli");
    }

    @Test
    void addItems_secondCall_usesTheSameList() {
        add(owner, freeText("Spüli", null, null));
        add(owner, freeText("Zewa", null, null));

        assertThat(getItems(owner)).extracting(ShoppingListItemUiDTO::getName).containsExactly("Spüli", "Zewa");
    }

    @Test
    void addItems_rejectsCustomIngredientOfOtherUser() {
        assertThatThrownBy(() -> add(owner, ingredientItem(foreignCustom, "1", Unit.GRAM)))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void addItems_rejectsUnknownIngredient() {
        ShoppingListItemUiDTO item = ingredientItem(spaghetti, "1", Unit.GRAM);
        item.getIngredient().setId(-1L);

        assertThatThrownBy(() -> add(owner, item)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void addItems_rejectsInvalidItems() {
        ShoppingListItemUiDTO both = ingredientItem(spaghetti, "1", Unit.GRAM);
        both.setName("Spaghetti");
        ShoppingListItemUiDTO withoutId = ingredientItem(spaghetti, "1", Unit.GRAM);
        withoutId.getIngredient().setId(null);

        for (ShoppingListItemUiDTO invalid : List.of(both, withoutId, freeText(" ", null, null), freeText(null, null, null)))
            assertThatThrownBy(() -> add(owner, invalid)).isInstanceOf(InvalidShoppingListItemException.class);
    }

    // ---------- merge ----------

    @Test
    void addItems_sameIngredientAndUnit_sumsAmounts() {
        add(owner, ingredientItem(spaghetti, "200", Unit.GRAM));
        add(owner, ingredientItem(spaghetti, "300", Unit.GRAM));

        assertThat(getItems(owner)).singleElement()
                .satisfies(item -> assertThat(item.getAmount()).isEqualByComparingTo("500"));
    }

    @Test
    void addItems_sameIngredientTwiceInOneCall_sumsAmounts() {
        add(owner, ingredientItem(spaghetti, "200", Unit.GRAM), ingredientItem(spaghetti, "300", Unit.GRAM));

        assertThat(getItems(owner)).singleElement()
                .satisfies(item -> assertThat(item.getAmount()).isEqualByComparingTo("500"));
    }

    @Test
    void addItems_differentUnit_addsSecondItem() {
        add(owner,
                ingredientItem(spaghetti, "200", Unit.GRAM),
                ingredientItem(spaghetti, "1", Unit.PACKAGE),
                ingredientItem(spaghetti, null, null));

        assertThat(getItems(owner)).hasSize(3);
    }

    @Test
    void addItems_missingAmount_keepsTheOther() {
        add(owner, ingredientItem(spaghetti, null, Unit.GRAM));
        add(owner, ingredientItem(spaghetti, "300", Unit.GRAM));
        add(owner, ingredientItem(spaghetti, null, Unit.GRAM));

        assertThat(getItems(owner)).singleElement()
                .satisfies(item -> assertThat(item.getAmount()).isEqualByComparingTo("300"));
    }

    @Test
    void addItems_sameFreeText_mergesIgnoringCase() {
        add(owner, freeText("Spüli", "1", Unit.PIECE));
        add(owner, freeText(" spüli ", "2", Unit.PIECE));

        assertThat(getItems(owner)).singleElement().satisfies(item -> {
            assertThat(item.getName()).isEqualTo("Spüli");
            assertThat(item.getAmount()).isEqualByComparingTo("3");
        });
    }

    @Test
    void addItems_freeTextNamedLikeIngredient_isNotMerged() {
        add(owner, ingredientItem(spaghetti, null, null), freeText("Spaghetti", null, null));

        assertThat(getItems(owner)).hasSize(2);
    }

    @Test
    void addItems_doesNotMergeIntoCheckedItem() {
        add(owner, ingredientItem(spaghetti, "200", Unit.GRAM));
        check(getItems(owner).getFirst());

        add(owner, ingredientItem(spaghetti, "300", Unit.GRAM));

        assertThat(getItems(owner)).extracting(ShoppingListItemUiDTO::isChecked).containsExactly(true, false);
    }

    // ---------- update ----------

    @Test
    void updateItem_changesAmountUnitAndChecked() {
        add(owner, ingredientItem(spaghetti, "200", Unit.GRAM));
        Long itemId = getItems(owner).getFirst().getId();

        ShoppingListItemUiDTO update = ingredientItem(spaghetti, "2", Unit.PACKAGE);
        update.setChecked(true);
        shoppingListService.updateItem(itemId, update, owner);
        dataSchemaTestUtils.flushAndClear();

        assertThat(getItems(owner)).singleElement().satisfies(item -> {
            assertThat(item.getAmount()).isEqualByComparingTo("2");
            assertThat(item.getUnit()).isEqualTo(Unit.PACKAGE);
            assertThat(item.isChecked()).isTrue();
        });
    }

    @Test
    void updateItem_rejectsItemOfOtherUser() {
        add(owner, freeText("Zewa", null, null));
        add(otherUser, freeText("Spüli", null, null));
        ShoppingListItemUiDTO foreignItem = getItems(otherUser).getFirst();

        assertThatThrownBy(() -> shoppingListService.updateItem(foreignItem.getId(), foreignItem, owner))
                .isInstanceOf(NotFoundException.class);
    }

    // ---------- remove ----------

    @Test
    void removeItem_removesItemAndReindexesPositions() {
        add(owner, freeText("Spüli", null, null), freeText("Zewa", null, null));

        shoppingListService.removeItem(getItems(owner).getFirst().getId(), owner);
        dataSchemaTestUtils.flushAndClear();

        assertThat(getItems(owner)).extracting(ShoppingListItemUiDTO::getName).containsExactly("Zewa");
        assertThat(shoppingListRepository.findByOwner(owner).orElseThrow().getItems())
                .extracting(ShoppingListItemEntity::getPosition).containsExactly(0);
    }

    @Test
    void removeItem_rejectsItemOfOtherUser() {
        add(otherUser, freeText("Spüli", null, null));
        Long foreignItemId = getItems(otherUser).getFirst().getId();

        assertThatThrownBy(() -> shoppingListService.removeItem(foreignItemId, owner))
                .isInstanceOf(NotFoundException.class);
        assertThat(getItems(otherUser)).hasSize(1);
    }

    @Test
    void removeCheckedItems_removesOnlyOwnCheckedItems() {
        add(owner, freeText("Spüli", null, null), freeText("Zewa", null, null));
        add(otherUser, freeText("Spüli", null, null));
        check(getItems(owner).getFirst());
        ShoppingListItemUiDTO foreignItem = getItems(otherUser).getFirst();
        foreignItem.setChecked(true);
        shoppingListService.updateItem(foreignItem.getId(), foreignItem, otherUser);

        shoppingListService.removeCheckedItems(owner);
        dataSchemaTestUtils.flushAndClear();

        assertThat(getItems(owner)).extracting(ShoppingListItemUiDTO::getName).containsExactly("Zewa");
        assertThat(getItems(otherUser)).hasSize(1);
    }

    @Test
    void removeCheckedItems_withoutList_doesNothing() {
        shoppingListService.removeCheckedItems(owner);

        assertThat(getItems(owner)).isEmpty();
    }

    // ---------- helpers ----------

    private List<ShoppingListItemUiDTO> add(UserEntity user, ShoppingListItemUiDTO... items) {
        List<ShoppingListItemUiDTO> result = shoppingListService.addItems(List.of(items), user, Language.EN).getItems();
        dataSchemaTestUtils.flushAndClear();
        return result;
    }

    private List<ShoppingListItemUiDTO> getItems(UserEntity user) {
        List<ShoppingListItemUiDTO> items = shoppingListService.get(user, Language.EN).getItems();
        dataSchemaTestUtils.flushAndClear();
        return items;
    }

    private void check(ShoppingListItemUiDTO item) {
        item.setChecked(true);
        shoppingListService.updateItem(item.getId(), item, owner);
        dataSchemaTestUtils.flushAndClear();
    }

    private UserEntity createUser() {
        UserEntity user = new UserEntity(UUID.randomUUID());
        entityManager.persist(user);
        return user;
    }

    private static IngredientEntity ingredient(String name, @Nullable UserEntity createdBy) {
        IngredientEntity ingredient = new IngredientEntity();
        ingredient.setCustomName(name);
        ingredient.setCreatedBy(createdBy);
        return ingredient;
    }

    private static ShoppingListItemUiDTO ingredientItem(
            IngredientEntity ingredient, @Nullable String amount, @Nullable Unit unit) {
        IngredientUiDTO ingredientDto = new IngredientUiDTO();
        ingredientDto.setId(ingredient.getId());
        ingredientDto.setName(ingredient.getName(Language.EN));
        ShoppingListItemUiDTO item = item(amount, unit);
        item.setIngredient(ingredientDto);
        return item;
    }

    private static ShoppingListItemUiDTO freeText(
            @Nullable String name, @Nullable String amount, @Nullable Unit unit) {
        ShoppingListItemUiDTO item = item(amount, unit);
        item.setName(name);
        return item;
    }

    private static ShoppingListItemUiDTO item(@Nullable String amount, @Nullable Unit unit) {
        ShoppingListItemUiDTO item = new ShoppingListItemUiDTO();
        item.setAmount(amount == null ? null : new BigDecimal(amount));
        item.setUnit(unit);
        return item;
    }
}
