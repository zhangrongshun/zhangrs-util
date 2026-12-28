package io.github.zhangrongshun.util.codec.exception;

/**
 * BaseN 解码失败异常。
 */
public class BaseNDecoderException extends Exception {

    public BaseNDecoderException(String message) {
        super(message);
    }

    public BaseNDecoderException(String message, Throwable cause) {
        super(message, cause);
    }
}
