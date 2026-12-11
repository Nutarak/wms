package com.example.wms.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** API のエラーを RFC 9457 (Problem Details) 形式で返す。 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail handleAuthentication(AuthenticationException e) {
		return problem(HttpStatus.UNAUTHORIZED, "認証エラー", "ユーザー名またはパスワードが正しくありません");
	}

	@ExceptionHandler(AccessDeniedException.class)
	ProblemDetail handleAccessDenied(AccessDeniedException e) {
		return problem(HttpStatus.FORBIDDEN, "権限エラー", "この操作を行う権限がありません");
	}

	@ExceptionHandler(NotFoundException.class)
	ProblemDetail handleNotFound(NotFoundException e) {
		return problem(HttpStatus.NOT_FOUND, "データなし", e.getMessage());
	}

	@ExceptionHandler(BadRequestException.class)
	ProblemDetail handleBadRequest(BadRequestException e) {
		return problem(HttpStatus.BAD_REQUEST, "入力エラー", e.getMessage());
	}

	@ExceptionHandler(ConflictException.class)
	ProblemDetail handleConflict(ConflictException e) {
		return problem(HttpStatus.CONFLICT, "更新できません", e.getMessage());
	}

	/** UNIQUE 制約違反。チェック後に別のリクエストが同じコードを登録した場合もここに来る。 */
	@ExceptionHandler(DuplicateKeyException.class)
	ProblemDetail handleDuplicateKey(DuplicateKeyException e) {
		return problem(HttpStatus.CONFLICT, "登録できません", "同じコードが既に登録されています");
	}

	/**
	 * その他の DB 制約違反（CHECK 制約など）。アプリのチェックをすり抜けた不整合を DB が止めた場合。
	 * 例：マイナス在庫・在庫を超える引当。
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail handleDataIntegrity(DataIntegrityViolationException e) {
		return problem(HttpStatus.CONFLICT, "更新できません", "データの整合性が取れないため処理できませんでした。画面を再読み込みしてやり直してください");
	}

	/** 入力チェックエラー。項目ごとのメッセージを errors に入れて返す。 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail handleValidation(MethodArgumentNotValidException e) {
		Map<String, String> errors = new LinkedHashMap<>();
		e.getBindingResult().getFieldErrors()
				.forEach(fe -> errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
		ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "入力エラー", "入力内容を確認してください");
		pd.setProperty("errors", errors);
		return pd;
	}

	/**
	 * リクエストの形式の誤り：JSON の構文エラー、URL やクエリの型違い（/api/items/abc、列挙型にない値、
	 * 存在しない日付）、必須のクエリパラメーターなし、Content-Type 違い。
	 * 何もしないと Spring 既定の形（timestamp / error / path）になるので、Problem Details にそろえる。
	 */
	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class, HttpMediaTypeNotSupportedException.class })
	ProblemDetail handleMalformedRequest(Exception e) {
		return problem(HttpStatus.BAD_REQUEST, "入力エラー", "リクエストの形式が正しくありません");
	}

	/** 存在しない API（/api/ 配下は画面の index.html を返さないため、ここに来る） */
	@ExceptionHandler(NoResourceFoundException.class)
	ProblemDetail handleNoResource(NoResourceFoundException e) {
		return problem(HttpStatus.NOT_FOUND, "データなし", "API が見つかりません");
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ProblemDetail handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
		return problem(HttpStatus.METHOD_NOT_ALLOWED, "入力エラー", "この URL では、その操作はできません");
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
		pd.setTitle(title);
		return pd;
	}
}
