package com.guilin.tourism.common;

import lombok.Data;
import java.io.Serializable;

@Data
public class Result<T> implements Serializable {
    private Integer code;
    private String  message;
    private T       data;

    public static <T> Result<T> success()                   { return of(200,"success",null); }
    public static <T> Result<T> success(T data)             { return of(200,"success",data); }
    public static <T> Result<T> success(String msg,T data)  { return of(200,msg,data); }
    public static <T> Result<T> error(String msg)           { return of(500,msg,null); }
    public static <T> Result<T> error(Integer code,String msg){ return of(code,msg,null); }
    public static <T> Result<T> unauthorized()              { return of(401,"未授权，请先登录",null); }
    public static <T> Result<T> forbidden()                 { return of(403,"无权限访问",null); }

    private static <T> Result<T> of(Integer code,String msg,T data){
        Result<T> r=new Result<>(); r.code=code; r.message=msg; r.data=data; return r;
    }
}
