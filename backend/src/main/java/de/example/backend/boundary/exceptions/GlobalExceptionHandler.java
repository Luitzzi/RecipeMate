package de.example.backend.boundary.exceptions;

import de.example.backend.service.exception.AlreadyExistsException;
import de.example.backend.service.exception.NoAccessException;
import de.example.backend.service.exception.InvalidMealPlanException;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.exception.feed.InvalidFeedSectionException;
import de.example.backend.service.exception.RateLimitExceededException;
import de.example.backend.service.exception.image.InvalidImageException;
import de.example.backend.service.exception.ingredient.InvalidIngredientException;
import de.example.backend.service.exception.mail.MailSendFailedException;
import de.example.backend.service.exception.shoppinglist.InvalidShoppingListItemException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicServiceException;

import de.example.backend.service.exception.chat.ChatResponseFailedException;
import de.example.backend.service.exception.user.AccountDeletionFailedException;
import de.example.backend.service.exception.user.UserNotFoundException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Log all exceptions Spring MVC raises itself, e.g. unreadable bodies and
     * failed bean validation.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request) {
        if (statusCode.isSameCodeAs(HttpStatus.BAD_REQUEST)
                || statusCode.isSameCodeAs(HttpStatus.UNSUPPORTED_MEDIA_TYPE)) {
            log.warn("Rejected invalid request {}: {}", request.getDescription(false), ex.getMessage());
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Element not found");
        return problem;
    }

    @ExceptionHandler(UserNotFoundException.class)
    ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("User not found");
        return problem;
    }

    @ExceptionHandler(AccountDeletionFailedException.class)
    ProblemDetail handleAccountDeletionFailed(AccountDeletionFailedException ex) {
        log.error("Account deletion failed", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The account could not be deleted. Please try again later.");
        problem.setTitle("Account deletion failed");
        return problem;
    }

    @ExceptionHandler(ChatResponseFailedException.class)
    ProblemDetail handleChatResponseFailed(ChatResponseFailedException ex) {
        log.error("Chat response failed", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
        problem.setTitle("Chat response failed unexpectedly");
        return problem;
    }

    @ExceptionHandler({ com.anthropic.errors.UnauthorizedException.class,
            com.anthropic.errors.PermissionDeniedException.class })
    public ResponseEntity<ProblemDetail> handleAiAuthFailed(AnthropicServiceException ex) {
        log.error("Anthropic auth failed, check API key config", ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "AI service currently unavailable"));
    }

    /**
     * Temporary problems of the AI service, the user can try again later.
     * For example due to exceeded rate limits of the AI Api
     */
    @ExceptionHandler({ com.anthropic.errors.RateLimitException.class,
            com.anthropic.errors.InternalServerException.class, com.anthropic.errors.AnthropicIoException.class })
    ProblemDetail handleAiOverloaded(AnthropicException ex) {
        log.warn("AI service overloaded or unreachable", ex);
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
        problem.setTitle("AI service overloaded");
        return problem;
    }

    @ExceptionHandler(NoAccessException.class)
    ProblemDetail handleNoAccess(NoAccessException ex) {
        log.warn("NoAccess error", ex);
        // Return NOT_FOUND instead of FORBIDDEN to avoid leaking existence information.
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Element not found");
        problem.setTitle("Element not found");
        return problem;
    }

    @ExceptionHandler(AlreadyExistsException.class)
    ProblemDetail handleAlreadyExists(AlreadyExistsException ex) {
        log.warn("AlreadyExists error", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Element already exists");
        return problem;
    }

    @ExceptionHandler(InvalidImageException.class)
    ProblemDetail handleInvalidImage(InvalidImageException ex) {
        log.warn("Invalid image request", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid image");
        return problem;
    }

    @ExceptionHandler(InvalidIngredientException.class)
    ProblemDetail handleInvalidIngredient(InvalidIngredientException ex) {
        log.warn("Invalid ingredient request", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid ingredient");
        return problem;
    }

    @ExceptionHandler(InvalidShoppingListItemException.class)
    ProblemDetail handleInvalidShoppingListItem(InvalidShoppingListItemException ex) {
        log.warn("Invalid shopping list item request", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid shopping list item");
        return problem;
    }

    @ExceptionHandler(MailSendFailedException.class)
    ProblemDetail handleMailSendFailed(MailSendFailedException ex) {
        log.error("Mail could not be sent", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
        problem.setTitle("Mail could not be sent");
        return problem;
    }

    @ExceptionHandler(RateLimitExceededException.class)
    ProblemDetail handleRateLimitExceeded(RateLimitExceededException ex) {
        log.warn("Rate limit exceeded");
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.TOO_MANY_REQUESTS);
        problem.setTitle("Rate limit exceeded");
        return problem;
    }

    @ExceptionHandler(InvalidMealPlanException.class)
    ProblemDetail handleInvalidMealPlan(InvalidMealPlanException ex) {
        log.warn("Invalid meal plan request", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid meal plan");
        return problem;
    }
}
