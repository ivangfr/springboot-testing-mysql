package com.ivanfranchin.userservice;

import static org.assertj.core.api.Assertions.assertThat;

import com.ivanfranchin.userservice.user.UserRepository;
import com.ivanfranchin.userservice.user.dto.CreateUserRequest;
import com.ivanfranchin.userservice.user.dto.UpdateUserRequest;
import com.ivanfranchin.userservice.user.dto.UserResponse;
import com.ivanfranchin.userservice.user.model.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.RestTestClient;

@AutoConfigureRestTestClient
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ImportTestcontainers(MySQLTestcontainers.class)
class UserServiceApplicationIT {

  @Autowired private RestTestClient restTestClient;

  @Autowired private UserRepository userRepository;

  @BeforeEach
  void setUp() {
    userRepository.deleteAll();
  }

  /* GET /api/users */

  @Test
  void testGetUsersWhenThereIsNone() {
    restTestClient
        .get()
        .uri(API_USERS_URL)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse[].class)
        .consumeWith(result -> assertThat(result.getResponseBody()).isEmpty());
  }

  @Test
  void testGetUsersWhenThereIsOne() {
    User user = getDefaultUser();
    userRepository.save(user);

    restTestClient
        .get()
        .uri(API_USERS_URL)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse[].class)
        .consumeWith(result -> {
          UserResponse[] body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body).hasSize(1);
          assertThat(body[0].id()).isEqualTo(user.getId());
          assertThat(body[0].username()).isEqualTo(user.getUsername());
          assertThat(body[0].email()).isEqualTo(user.getEmail());
          assertThat(body[0].birthday()).isEqualTo(user.getBirthday());
        });
  }

  /* GET /api/users/{id} */

  @Test
  void testGetUserByIdWhenNonExistent() {
    Long id = 1L;
    String url = String.format(API_USERS_ID_URL, id);

    restTestClient
        .get()
        .uri(url)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.NOT_FOUND)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(404);
          assertThat(body.error()).isEqualTo(ERROR_NOT_FOUND);
          assertThat(body.message()).isEqualTo("User with id '" + id + "' doesn't exist.");
          assertThat(body.path()).isEqualTo(url);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_NOT_FOUND);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testGetUserByIdWhenExistent() {
    User user = getDefaultUser();
    userRepository.save(user);

    String url = String.format(API_USERS_ID_URL, user.getId());

    restTestClient
        .get()
        .uri(url)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse.class)
        .consumeWith(result -> {
          UserResponse body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.id()).isEqualTo(user.getId());
          assertThat(body.username()).isEqualTo(user.getUsername());
          assertThat(body.email()).isEqualTo(user.getEmail());
          assertThat(body.birthday()).isEqualTo(user.getBirthday());
        });
  }

  /* GET /api/users?username= */

  @Test
  void testGetUserByUsernameWhenNonExistent() {
    restTestClient
        .get()
        .uri(API_USERS_URL + "?username=ivan")
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.NOT_FOUND)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(404);
          assertThat(body.error()).isEqualTo(ERROR_NOT_FOUND);
          assertThat(body.message()).isEqualTo("User with username 'ivan' doesn't exist.");
          assertThat(body.path()).isEqualTo(API_USERS_URL);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_NOT_FOUND);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testGetUserByUsernameWhenExistent() {
    User user = getDefaultUser();
    userRepository.save(user);

    restTestClient
        .get()
        .uri(API_USERS_URL + "?username=" + user.getUsername())
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse[].class)
        .consumeWith(result -> {
          UserResponse[] body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body).hasSize(1);
          assertThat(body[0].id()).isEqualTo(user.getId());
          assertThat(body[0].username()).isEqualTo(user.getUsername());
          assertThat(body[0].email()).isEqualTo(user.getEmail());
          assertThat(body[0].birthday()).isEqualTo(user.getBirthday());
        });
  }

  /* POST /api/users */

  @Test
  void testCreateUserInformingValidInfo() {
    CreateUserRequest createUserRequest =
        new CreateUserRequest("ivan", "ivan@test", LocalDate.parse("2018-01-01"));

    UserResponse body =
        restTestClient
            .post()
            .uri(API_USERS_URL)
            .body(createUserRequest)
            .exchange()
            .expectStatus()
            .isEqualTo(HttpStatus.CREATED)
            .expectBody(UserResponse.class)
            .returnResult()
            .getResponseBody();

    assertThat(body).isNotNull();
    assertThat(body.id()).isNotNull();
    assertThat(body.username()).isEqualTo(createUserRequest.username());
    assertThat(body.email()).isEqualTo(createUserRequest.email());
    assertThat(body.birthday()).isEqualTo(createUserRequest.birthday());

    Optional<User> userOptional = userRepository.findById(body.id());
    assertThat(userOptional).isPresent();
    userOptional.ifPresent(userCreated -> {
      assertThat(userCreated.getUsername()).isEqualTo(createUserRequest.username());
      assertThat(userCreated.getEmail()).isEqualTo(createUserRequest.email());
      assertThat(userCreated.getBirthday()).isEqualTo(createUserRequest.birthday());
      assertThat(userCreated.getCreatedOn()).isNotNull();
      assertThat(userCreated.getUpdatedOn()).isNotNull();
    });
  }

  @Test
  void testCreateUserWhenInformingExistentUsername() {
    User user = getDefaultUser();
    userRepository.save(user);

    CreateUserRequest createUserRequest =
        new CreateUserRequest(user.getUsername(), "ivan2@test", LocalDate.parse("2018-01-01"));

    restTestClient
        .post()
        .uri(API_USERS_URL)
        .body(createUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(409);
          assertThat(body.error()).isEqualTo(ERROR_CONFLICT);
          assertThat(body.message()).isEqualTo(MSG_USERNAME_EMAIL_ALREADY_EXISTS);
          assertThat(body.path()).isEqualTo(API_USERS_URL);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_USER_DATA_DUPLICATED);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testCreateUserWhenInformingExistentEmail() {
    User user = getDefaultUser();
    userRepository.save(user);

    CreateUserRequest createUserRequest =
        new CreateUserRequest("ivan2", user.getEmail(), LocalDate.parse("2018-01-01"));

    restTestClient
        .post()
        .uri(API_USERS_URL)
        .body(createUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(409);
          assertThat(body.error()).isEqualTo(ERROR_CONFLICT);
          assertThat(body.message()).isEqualTo(MSG_USERNAME_EMAIL_ALREADY_EXISTS);
          assertThat(body.path()).isEqualTo(API_USERS_URL);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_USER_DATA_DUPLICATED);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testCreateUserInformingInvalidEmailFormat() {
    CreateUserRequest createUserRequest =
        new CreateUserRequest("ivan", "ivan", LocalDate.parse("2018-01-01"));

    restTestClient
        .post()
        .uri(API_USERS_URL)
        .body(createUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.BAD_REQUEST)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(400);
          assertThat(body.error()).isEqualTo(ERROR_BAD_REQUEST);
          assertThat(body.message())
              .isEqualTo("Validation failed for object='createUserRequest'. Error count: 1");
          assertThat(body.path()).isEqualTo(API_USERS_URL);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_BAD_REQUEST);
          assertThat(body.errors()).hasSize(1);
          assertThat(body.errors().getFirst().codes())
              .contains(
                  "Email.createUserRequest.email",
                  "Email.email",
                  "Email.java.lang.String",
                  "Email");
          assertThat(body.errors().getFirst().defaultMessage())
              .isEqualTo("must be a well-formed email address");
          assertThat(body.errors().getFirst().objectName()).isEqualTo("createUserRequest");
          assertThat(body.errors().getFirst().field()).isEqualTo("email");
          assertThat(body.errors().getFirst().rejectedValue()).isEqualTo("ivan");
          assertThat(body.errors().getFirst().bindingFailure()).isFalse();
          assertThat(body.errors().getFirst().code()).isEqualTo("Email");
        });
  }

  @Test
  void testCreateUserNotInformingUsername() {
    CreateUserRequest createUserRequest =
        new CreateUserRequest(null, "ivan@test", LocalDate.parse("2018-01-01"));

    restTestClient
        .post()
        .uri(API_USERS_URL)
        .body(createUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.BAD_REQUEST)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(400);
          assertThat(body.error()).isEqualTo(ERROR_BAD_REQUEST);
          assertThat(body.message())
              .isEqualTo("Validation failed for object='createUserRequest'. Error count: 1");
          assertThat(body.path()).isEqualTo(API_USERS_URL);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_BAD_REQUEST);
          assertThat(body.errors()).hasSize(1);
        });
  }

  @Test
  void testCreateUserNotInformingBirthday() {
    CreateUserRequest createUserRequest = new CreateUserRequest("ivan", "ivan@test", null);

    restTestClient
        .post()
        .uri(API_USERS_URL)
        .body(createUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.BAD_REQUEST)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(400);
          assertThat(body.error()).isEqualTo(ERROR_BAD_REQUEST);
          assertThat(body.message())
              .isEqualTo("Validation failed for object='createUserRequest'. Error count: 1");
          assertThat(body.path()).isEqualTo(API_USERS_URL);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_BAD_REQUEST);
          assertThat(body.errors()).hasSize(1);
        });
  }

  /* PATCH /api/users/{id} */

  @Test
  void testUpdateUserWhenNoFieldChanges() {
    User user = getDefaultUser();
    userRepository.save(user);

    UpdateUserRequest updateUserRequest = new UpdateUserRequest(user.getUsername(), null, null);
    String url = String.format(API_USERS_ID_URL, user.getId());

    restTestClient
        .patch()
        .uri(url)
        .body(updateUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse.class)
        .consumeWith(result -> {
          UserResponse body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.id()).isEqualTo(user.getId());
          assertThat(body.username()).isEqualTo(user.getUsername());
          assertThat(body.email()).isEqualTo(user.getEmail());
          assertThat(body.birthday()).isEqualTo(user.getBirthday());
        });
  }

  @Test
  void testUpdateUserWhenNonExisting() {
    Long id = 1L;
    UpdateUserRequest updateUserRequest =
        new UpdateUserRequest("ivan", "ivan@test", LocalDate.parse("2018-01-01"));
    String url = String.format(API_USERS_ID_URL, id);

    restTestClient
        .patch()
        .uri(url)
        .body(updateUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.NOT_FOUND)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(404);
          assertThat(body.error()).isEqualTo(ERROR_NOT_FOUND);
          assertThat(body.message()).isEqualTo("User with id '" + id + "' doesn't exist.");
          assertThat(body.path()).isEqualTo(url);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_NOT_FOUND);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testUpdateUserWhenUpdatingUsernameWithExistingOne() {
    User user1 = userRepository.save(new User("ivan", "ivan@test", LocalDate.parse("2018-01-01")));
    User user2 =
        userRepository.save(new User("ivan2", "ivan2@test", LocalDate.parse("2018-02-02")));

    UpdateUserRequest updateUserRequest = new UpdateUserRequest(user2.getUsername(), null, null);
    String url = String.format(API_USERS_ID_URL, user1.getId());

    restTestClient
        .patch()
        .uri(url)
        .body(updateUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(409);
          assertThat(body.error()).isEqualTo(ERROR_CONFLICT);
          assertThat(body.message()).isEqualTo(MSG_USERNAME_EMAIL_ALREADY_EXISTS);
          assertThat(body.path()).isEqualTo(url);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_USER_DATA_DUPLICATED);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testUpdateUserWhenUpdatingEmailWithExistingOne() {
    User user1 = userRepository.save(new User("ivan", "ivan@test", LocalDate.parse("2018-01-01")));
    User user2 =
        userRepository.save(new User("ivan2", "ivan2@test", LocalDate.parse("2018-02-02")));

    UpdateUserRequest updateUserRequest = new UpdateUserRequest("ivan3", user2.getEmail(), null);
    String url = String.format(API_USERS_ID_URL, user1.getId());

    restTestClient
        .patch()
        .uri(url)
        .body(updateUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(409);
          assertThat(body.error()).isEqualTo(ERROR_CONFLICT);
          assertThat(body.message()).isEqualTo(MSG_USERNAME_EMAIL_ALREADY_EXISTS);
          assertThat(body.path()).isEqualTo(url);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_USER_DATA_DUPLICATED);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testUpdateUserWhenUpdatingUsernameAndEmailWithUniqueValues() {
    User user = getDefaultUser();
    userRepository.save(user);

    UpdateUserRequest updateUserRequest = new UpdateUserRequest("ivan2", "ivan2@test", null);
    String url = String.format(API_USERS_ID_URL, user.getId());

    restTestClient
        .patch()
        .uri(url)
        .body(updateUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse.class)
        .consumeWith(result -> {
          UserResponse body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.id()).isEqualTo(user.getId());
          assertThat(body.username()).isEqualTo(updateUserRequest.username());
          assertThat(body.email()).isEqualTo(updateUserRequest.email());
          assertThat(body.birthday()).isEqualTo(user.getBirthday());
        });

    Optional<User> userOptional = userRepository.findById(user.getId());
    assertThat(userOptional).isPresent();
    userOptional.ifPresent(userUpdated -> {
      assertThat(userUpdated.getUsername()).isEqualTo(updateUserRequest.username());
      assertThat(userUpdated.getEmail()).isEqualTo(updateUserRequest.email());
      assertThat(userUpdated.getBirthday()).isEqualTo(user.getBirthday());
      assertThat(userUpdated.getCreatedOn()).isNotNull();
      assertThat(userUpdated.getUpdatedOn()).isNotNull();
    });
  }

  @Test
  void testUpdateUserWhenUpdatingBirthday() {
    User user = getDefaultUser();
    userRepository.save(user);

    UpdateUserRequest updateUserRequest =
        new UpdateUserRequest("ivan2", null, LocalDate.parse("2018-02-02"));
    String url = String.format(API_USERS_ID_URL, user.getId());

    restTestClient
        .patch()
        .uri(url)
        .body(updateUserRequest)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.OK)
        .expectBody(UserResponse.class)
        .consumeWith(result -> {
          UserResponse body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.id()).isEqualTo(user.getId());
          assertThat(body.username()).isEqualTo(updateUserRequest.username());
          assertThat(body.email()).isEqualTo(user.getEmail());
          assertThat(body.birthday()).isEqualTo(updateUserRequest.birthday());
        });

    Optional<User> userOptional = userRepository.findById(user.getId());
    assertThat(userOptional).isPresent();
    userOptional.ifPresent(userUpdated -> {
      assertThat(userUpdated.getUsername()).isEqualTo(updateUserRequest.username());
      assertThat(userUpdated.getEmail()).isEqualTo(user.getEmail());
      assertThat(userUpdated.getBirthday()).isEqualTo(updateUserRequest.birthday());
    });
  }

  /* DELETE /api/users/{id} */

  @Test
  void testDeleteUserWhenNonExistent() {
    Long id = 1L;
    String url = String.format(API_USERS_ID_URL, id);

    restTestClient
        .delete()
        .uri(url)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.NOT_FOUND)
        .expectBody(MessageError.class)
        .consumeWith(result -> {
          MessageError body = result.getResponseBody();
          assertThat(body).isNotNull();
          assertThat(body.timestamp()).isNotEmpty();
          assertThat(body.status()).isEqualTo(404);
          assertThat(body.error()).isEqualTo(ERROR_NOT_FOUND);
          assertThat(body.message()).isEqualTo("User with id '" + id + "' doesn't exist.");
          assertThat(body.path()).isEqualTo(url);
          assertThat(body.errorCode()).isEqualTo(ERROR_CODE_NOT_FOUND);
          assertThat(body.errors()).isNull();
        });
  }

  @Test
  void testDeleteUserWhenExistent() {
    User user = getDefaultUser();
    userRepository.save(user);

    String url = String.format(API_USERS_ID_URL, user.getId());

    restTestClient
        .delete()
        .uri(url)
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.NO_CONTENT)
        .expectBody(Void.class);

    Optional<User> userOptional = userRepository.findById(user.getId());
    assertThat(userOptional).isNotPresent();
  }

  private User getDefaultUser() {
    return new User("ivan", "ivan@test", LocalDate.parse("2018-01-01"));
  }

  private record MessageError(
      String timestamp,
      int status,
      String error,
      String message,
      String path,
      String errorCode,
      List<ErrorDetail> errors) {

    private record ErrorDetail(
        List<String> codes,
        String defaultMessage,
        String objectName,
        String field,
        String rejectedValue,
        boolean bindingFailure,
        String code) {}
  }

  private static final String API_USERS_URL = "/api/users";
  private static final String API_USERS_ID_URL = "/api/users/%s";

  private static final String ERROR_NOT_FOUND = "Not Found";
  private static final String ERROR_CODE_NOT_FOUND = "UserNotFound";
  private static final String ERROR_BAD_REQUEST = "Bad Request";
  private static final String ERROR_CODE_BAD_REQUEST = "BadRequest";
  private static final String ERROR_CONFLICT = "Conflict";
  private static final String ERROR_CODE_USER_DATA_DUPLICATED = "UserDataDuplicated";

  private static final String MSG_USERNAME_EMAIL_ALREADY_EXISTS =
      "The username and/or email informed already exists.";
}
