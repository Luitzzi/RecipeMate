package de.example.backend.entity.authz;

import com.querydsl.core.types.dsl.BooleanExpression;

import de.example.backend.entity.user.QUserEntity;
import de.example.backend.entity.user.UserEntity;
import jakarta.annotation.Nullable;

/**
 * Entity that belongs to one user, or to nobody if it is public.
 * The owner can view and modify it. Public entities can be viewed by all and
 * modified by nobody.
 */
public interface OwnedEntity extends AccessControlledEntity {

    /**
     * Null if the entity is public (e.g. seeded data).
     */
    @Nullable
    UserEntity getOwner();

    default boolean isPublic() {
        return getOwner() == null;
    }

    @Override
    default boolean isAccessibleBy(UserEntity user) {
        return isPublic() || isOwner(user);
    }

    @Override
    default boolean isEditableBy(UserEntity user) {
        return isOwner(user);
    }

    /**
     * Query form of {@link #isAccessibleBy(UserEntity)}, for queries that return many
     * entities.
     * Every query on an {@code OwnedEntity} uses this predicate instead of writing
     * the rule itself.
     * Both must express the same rule, change them together.
     * {@code OwnedEntityVisibilityTest} checks that.
     *
     * @param owner the owner path of the queried entity, e.g.
     *              {@code QRecipeEntity.recipeEntity.owner}
     */
    static BooleanExpression viewableBy(QUserEntity owner, UserEntity subject) {
        return owner.isNull().or(owner.eq(subject));
    }

    private boolean isOwner(UserEntity user) {
        UserEntity owner = getOwner();
        return owner != null && owner.getId().equals(user.getId());
    }
}
