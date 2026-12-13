package de.example.backend.repository.query;

import com.querydsl.jpa.impl.JPAQueryFactory;
import de.example.backend.entity.Language;
import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.ingredient.QIngredientEntity;
import de.example.backend.entity.ingredient.QIngredientTranslationEntity;
import de.example.backend.entity.user.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class IngredientQueries {

    private final JPAQueryFactory queryFactory;

    private final QIngredientEntity ENTITY = QIngredientEntity.ingredientEntity;
    private final QIngredientTranslationEntity INGREDIENT_TRANSLATION_ENTITY = QIngredientTranslationEntity.ingredientTranslationEntity;

    public List<IngredientEntity> findAllViewableBy(UserEntity subject) {
        return queryFactory.select(ENTITY)
                .from(ENTITY)
                .where(OwnedEntity.viewableBy(ENTITY.createdBy, subject))
                .fetch();
    }

    public Optional<IngredientEntity> getStandingDataByEnglishName(String englishName) {
        return getStandingDataByTranslation(englishName, Language.EN);
    }

    public Optional<IngredientEntity> getStandingDataByTranslation(String translation, Language language) {
        IngredientEntity ingredient = queryFactory.select(ENTITY)
                .from(ENTITY)
                .join(ENTITY.translationsByLanguage, INGREDIENT_TRANSLATION_ENTITY)
                .where(ENTITY.createdBy.isNull()
                        .and(INGREDIENT_TRANSLATION_ENTITY.id.language.eq(language))
                        .and(INGREDIENT_TRANSLATION_ENTITY.translation.eq(translation)))
                .fetchOne();
        return Optional.ofNullable(ingredient);
    }

    public Optional<IngredientEntity> getStandingDataByAnyTranslation(String translation) {
        IngredientEntity ingredient = queryFactory.select(ENTITY)
                .from(ENTITY)
                .join(ENTITY.translationsByLanguage, INGREDIENT_TRANSLATION_ENTITY)
                .where(ENTITY.createdBy.isNull()
                        .and(INGREDIENT_TRANSLATION_ENTITY.translation.eq(translation)))
                .fetchOne();
        return Optional.ofNullable(ingredient);
    }
}
