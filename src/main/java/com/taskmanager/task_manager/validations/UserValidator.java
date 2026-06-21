package com.taskmanager.task_manager.validations;


import com.taskmanager.task_manager.dtos.UserRecordDto;
import com.taskmanager.task_manager.services.UserService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

@Component
@Log4j2
public class UserValidator implements Validator {

    final Validator validator;
    final UserService userService;

    public UserValidator(@Qualifier("defaultValidator") Validator validator, UserService userService) {
        this.validator = validator;
        this.userService = userService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return false;
    }

    @Override
    public void validate(Object o, Errors errors) {
        UserRecordDto userRecordDto = (UserRecordDto) o;
        validator.validate(userRecordDto, errors);
        if (!errors.hasErrors()) {
            validateUsername(userRecordDto, errors);
            validateEmail(userRecordDto, errors);
        }

    }

    private void validateUsername(UserRecordDto userRecordDto, Errors errors) {
        if (userService.existsByUsername(userRecordDto.username())) {
            errors.rejectValue("username", "usernameConflict", "Error: Username is already in Taken!");
            log.error("Error: validation username: {}", userRecordDto.username());
        }
    }

    private void validateEmail(UserRecordDto userRecordDto, Errors errors) {
        if (userService.existsByEmail(userRecordDto.email())) {
            errors.rejectValue("email", "emailConflict", "Error: Email is already in Taken!");
            log.error("Error: validation email: {}", userRecordDto.email());
        }
    }
}
