package de.example.backend.repository.query;

import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.folder.QFolderEntity;
import de.example.backend.entity.image.QImageEntity;
import de.example.backend.entity.recipe.Cuisine;
import de.example.backend.entity.recipe.Diet;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.recipe.RecipeProperty;
import de.example.backend.entity.user.UserEntity;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import de.example.backend.entity.recipe.QRecipeEntity;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RecipeQueries {

    private final JPAQueryFactory queryFactory;

    private final QRecipeEntity ENTITY = QRecipeEntity.recipeEntity;

    public Optional<RecipeEntity> findRandomPublic() {
        return Optional.ofNullable(queryFactory.selectFrom(ENTITY)
                .where(ENTITY.owner.isNull())
                .orderBy(Expressions.numberTemplate(Double.class, "random()").asc())
                .fetchFirst());
    }

    /**
     * Own and public recipes of the subject.
     */
    public List<RecipeEntity> findAllViewableBy(UserEntity subject) {
        return queryFactory.selectFrom(ENTITY)
                .where(OwnedEntity.viewableBy(ENTITY.owner, subject))
                .fetch();
    }

    /**
     * Ordered from newest to oldest. The sort of the pageable is not applied.
     */
    public Page<RecipeEntity> findPageViewableMatchingFilter(RecipeFilterUiDTO filter, UserEntity subject,
                                                             Pageable pageable) {
        Predicate viewableAndFilterCriteria = canBeViewedByAndMatchesFilter(filter, subject);

        List<RecipeEntity> recipes = queryFactory.selectFrom(ENTITY)
                .where(viewableAndFilterCriteria)
                .orderBy(ENTITY.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        return PageableExecutionUtils.getPage(recipes, pageable, () -> getTotalCount(viewableAndFilterCriteria));
    }

    /**
     * Loads compact recipes the subject can view (own and public) without ingredients and steps,
     * ordered from newest to oldest. The sort of the pageable is not applied.
     *
     * @param properties The recipes must have all of them. Empty for no restriction.
     */
    public Page<RecipeSummaryProjection> findSummaryPageViewableWithProperties(UserEntity subject,
                                                                               Set<RecipeProperty> properties, Pageable pageable) {
        Predicate criteria = Expressions.allOf(
                OwnedEntity.viewableBy(ENTITY.owner, subject),
                hasAllProperties(properties));
        QImageEntity coverImage = new QImageEntity("coverImage");

        List<RecipeSummaryProjection> recipes = queryFactory
                .select(Projections.constructor(RecipeSummaryProjection.class,
                        ENTITY.id,
                        ENTITY.title,
                        ENTITY.cookTimeInMinutes,
                        ENTITY.difficulty,
                        ENTITY.diet,
                        coverImage.key,
                        ENTITY.averageRating))
                .from(ENTITY)
                // The cover image is the image at position 0 of the ordered image list.
                // Joining only that position keeps one row per recipe.
                .leftJoin(ENTITY.images, coverImage)
                .on(Expressions.numberTemplate(Integer.class, "index({0})", coverImage).eq(0))
                .where(criteria)
                .orderBy(ENTITY.createdAt.desc(), ENTITY.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        return PageableExecutionUtils.getPage(recipes, pageable, () -> getTotalCount(criteria));
    }

    public Long getTotalCount(Predicate viewableAndFilterCriteria) {
        return queryFactory.select(ENTITY.count())
                .from(ENTITY)
                .where(viewableAndFilterCriteria)
                .fetchOne();
    }

    /**
     * Finds the distinct titles starting with the prefix.
     * Limits the result to 50 Titles and prioritizes results with a low distance to
     * the prefix.
     * For example the search for "a" should result to "ab", "abc", not to long
     * results like "aaaaaaaaaa".
     * For long results the user have to search more specifically.
     * <p>
     * Only titles of recipes the subject can view are considered.
     */
    public List<String> findTop50DistinctTitlesStartingWithAndLowDistanceTo(String prefix, UserEntity subject) {
        return queryFactory.select(ENTITY.title)
                .from(ENTITY)
                .where(viewableAndTitleStartsWith(prefix, subject))
                .groupBy(ENTITY.title)
                .orderBy(lowDistanceToPrefix())
                .limit(50)
                .fetch();
    }

    /**
     * Same search as {@link #findTop50DistinctTitlesStartingWithAndLowDistanceTo}, but returns the recipes.
     * Recipes with the same title are all part of the result.
     */
    public List<RecipeEntity> findTop50StartingWithAndLowDistanceTo(String prefix, UserEntity subject) {
        return queryFactory.selectFrom(ENTITY)
                .where(viewableAndTitleStartsWith(prefix, subject))
                .orderBy(lowDistanceToPrefix())
                .limit(50)
                .fetch();
    }

    private Predicate viewableAndTitleStartsWith(String prefix, UserEntity subject) {
        return Expressions.allOf(
                ENTITY.title.startsWithIgnoreCase(prefix),
                OwnedEntity.viewableBy(ENTITY.owner, subject));
    }

    // All matches start with the prefix, so a shorter title is closer to it
    private OrderSpecifier<?>[] lowDistanceToPrefix() {
        return new OrderSpecifier<?>[]{ENTITY.title.length().asc(), ENTITY.title.asc()};
    }

    private Predicate canBeViewedByAndMatchesFilter(RecipeFilterUiDTO filter, UserEntity subject) {
        return Expressions.allOf(
                OwnedEntity.viewableBy(ENTITY.owner, subject),
                titleContains(filter.getTitle()),
                languageEquals(filter.getLanguage()),
                dietMatchesSearchedDiet(filter.getDiet()),
                cookTimeIsAtMost(filter.getMaxCookTimeInMinutes()),
                difficultyIsAtMost(filter.getMaxDifficulty()),
                hasAtLeastOneOfCuisines(filter.getCuisines()),
                hasAllProperties(filter.getProperties()),
                containsAllIngredients(filter.getIngredientIds()),
                isInFolder(filter.getFolderId()));
    }

    @Nullable
    private BooleanExpression titleContains(@Nullable String title) {
        return StringUtils.hasText(title) ? ENTITY.title.containsIgnoreCase(title.strip()) : null;
    }

    @Nullable
    private BooleanExpression languageEquals(@Nullable Language language) {
        return language != null ? ENTITY.language.eq(language) : null;
    }

    @Nullable
    private BooleanExpression dietMatchesSearchedDiet(@Nullable Diet searchedDiet) {
        return searchedDiet != null ? ENTITY.diet.in(searchedDiet.getRecipeDietsMatchingThisDiet()) : null;
    }

    @Nullable
    private BooleanExpression cookTimeIsAtMost(@Nullable Integer maxCookTimeInMinutes) {
        return maxCookTimeInMinutes != null ? ENTITY.cookTimeInMinutes.loe(maxCookTimeInMinutes) : null;
    }

    @Nullable
    private BooleanExpression difficultyIsAtMost(@Nullable Integer maxDifficulty) {
        return maxDifficulty != null ? ENTITY.difficulty.loe(maxDifficulty) : null;
    }

    @Nullable
    private BooleanExpression hasAtLeastOneOfCuisines(Set<Cuisine> cuisines) {
        return cuisines.isEmpty() ? null : ENTITY.cuisines.any().in(cuisines);
    }

    private BooleanExpression hasAllProperties(Set<RecipeProperty> properties) {
        return Expressions.allOf(properties.stream()
                .map(property -> ENTITY.properties.any().eq(property))
                .toArray(BooleanExpression[]::new));
    }

    private BooleanExpression containsAllIngredients(List<Long> ingredientIds) {
        return Expressions.allOf(ingredientIds.stream()
                .map(ingredientId -> ENTITY.ingredients.any().ingredient.id.eq(ingredientId))
                .toArray(BooleanExpression[]::new));
    }

    @Nullable
    private BooleanExpression isInFolder(@Nullable Long folderId) {
        if (folderId == null)
            return null;
        QFolderEntity folder = QFolderEntity.folderEntity;
        return JPAExpressions.selectOne()
                .from(folder)
                .where(folder.id.eq(folderId),
                        folder.recipes.contains(ENTITY))
                .exists();
    }
}
