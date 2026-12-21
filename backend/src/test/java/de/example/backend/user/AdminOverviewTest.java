package de.example.backend.user;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.admin.AdminRecipeUiDTO;
import de.example.backend.boundary.dto.admin.AdminUserUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.recipe.DataSchemaTestUtils;
import de.example.backend.service.RecipeService;
import de.example.backend.service.UserService;
import de.example.backend.service.exception.user.UserNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.UUID;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Admin overviews: all users with their recipe count, and the recipes of one user, both paged.
 */
@SpringBootTest
@Transactional
class AdminOverviewTest {

    @Autowired
    private UserService userService;
    @Autowired
    private RecipeService recipeService;
    @Autowired
    private DataSchemaTestUtils dataSchemaTestUtils;
    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;

    private UserEntity owner;
    private UserEntity otherUser;

    @BeforeEach
    void setUp() {
        owner = new UserEntity(UUID.randomUUID());
        otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(owner);
        entityManager.persist(otherUser);
        dataSchemaTestUtils.flushAndClear();
    }

    @Test
    void getUsers_containsRecipeCounts() {
        createRecipe("A", owner);
        createRecipe("B", owner);
        dataSchemaTestUtils.flushAndClear();

        // getForAdmin and getPageForAdmin share the counting, the page is independent of the users in the dev DB
        assertThat(userService.getForAdmin(owner.getId()).getRecipeCount()).isEqualTo(2L);
        assertThat(userService.getForAdmin(otherUser.getId()).getRecipeCount()).isZero();
    }

    @Test
    void getUsers_secondPageDoesNotRepeatTheFirst() {
        PageUiDTO<AdminUserUiDTO> first = userService.getPageForAdmin(PageRequest.of(0, 1));
        PageUiDTO<AdminUserUiDTO> second = userService.getPageForAdmin(PageRequest.of(1, 1));

        assertThat(first.getContent()).hasSize(1);
        assertThat(second.getContent()).hasSize(1);
        assertThat(second.getContent().getFirst().getId()).isNotEqualTo(first.getContent().getFirst().getId());
        assertThat(first.getTotalElements()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void getRecipesOfUser_containsOnlyRecipesOfThatUser() {
        Long own = createRecipe("Own", owner);
        Long foreign = createRecipe("Foreign", otherUser);
        dataSchemaTestUtils.flushAndClear();

        PageUiDTO<AdminRecipeUiDTO> page = recipeService.getPageOfOwnerForAdmin(owner.getId(), PageRequest.of(0, 20));

        assertThat(page.getContent()).extracting(AdminRecipeUiDTO::getId).containsExactly(own);
        assertThat(page.getContent()).extracting(AdminRecipeUiDTO::getId).doesNotContain(foreign);
        assertThat(page.getContent().getFirst().getTitle()).isEqualTo("Own");
    }

    @Test
    void getRecipesOfUser_pagesNewestFirst() {
        Long older = createRecipe("Older", owner);
        Long newer = createRecipe("Newer", owner);
        dataSchemaTestUtils.flushAndClear();

        PageUiDTO<AdminRecipeUiDTO> first = recipeService.getPageOfOwnerForAdmin(owner.getId(), PageRequest.of(0, 1));
        PageUiDTO<AdminRecipeUiDTO> second = recipeService.getPageOfOwnerForAdmin(owner.getId(), PageRequest.of(1, 1));

        assertThat(first.getTotalElements()).isEqualTo(2);
        assertThat(first.getContent()).extracting(AdminRecipeUiDTO::getId).containsExactly(newer);
        assertThat(second.getContent()).extracting(AdminRecipeUiDTO::getId).containsExactly(older);
    }

    @Test
    void getUser_unknownUser_throws() {
        assertThatThrownBy(() -> userService.getForAdmin(UUID.randomUUID()))
                .isInstanceOf(UserNotFoundException.class);
    }

    private Long createRecipe(String title, UserEntity user) {
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setTitle(title);
        return recipeService.create(recipe, user).getId();
    }
}
