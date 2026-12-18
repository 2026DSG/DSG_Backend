package example.dsg_be.domain.user.exception;

import example.dsg_be.global.error.excpetion.BusinessException;
import example.dsg_be.global.error.excpetion.ErrorCode;

public class LoginLockedException extends BusinessException {
    public static final LoginLockedException EXCEPTION = new LoginLockedException();
    public LoginLockedException() {
        super(ErrorCode.Login_Locked_Exception);
    }
}
