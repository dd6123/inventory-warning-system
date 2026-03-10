package com.ali.invwarn.common.api;

public interface ResultCode {
    int OK = 0;
    int BAD_REQUEST = 400;
    int UNAUTHORIZED = 401;
    int NOT_FOUND = 404;
    int INTERNAL_ERROR = 500;

    int STOCK_NOT_ENOUGH = 10001;
}
