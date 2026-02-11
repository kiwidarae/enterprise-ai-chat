package com.enterprise.ai.chat.conversation.controller

import com.enterprise.ai.chat.conversation.dto.*
import com.enterprise.ai.chat.conversation.service.ConversationService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@Tag(name = "Conversation", description = "대화 관리 API")
@RestController
@RequestMapping("/api/v1/conversations")
class ConversationController(
    private val conversationService: ConversationService
) {

    companion object {
        private const val DEV_DEFAULT_USER_ID = "00000000-0000-0000-0000-000000000001"
    }

    private fun getUserId(userIdHeader: String?): String {
        return userIdHeader?.takeIf { it.isNotBlank() } ?: DEV_DEFAULT_USER_ID
    }

    @Operation(
        summary = "대화 목록 조회",
        description = "사용자의 모든 대화 목록을 최신순으로 조회합니다."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공")
    )
    @GetMapping
    fun getConversations(
        @Parameter(description = "사용자 ID (개발용, 미입력시 기본값 사용)")
        @RequestHeader("X-User-Id", required = false) userId: String?
    ): Flux<ConversationResponse> {
        return conversationService.getConversations(getUserId(userId))
    }

    @Operation(
        summary = "대화 상세 조회",
        description = "특정 대화의 모든 메시지를 포함한 상세 정보를 조회합니다."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "대화를 찾을 수 없음")
    )
    @GetMapping("/{id}")
    fun getConversation(
        @Parameter(description = "대화 ID") @PathVariable id: String,
        @Parameter(description = "사용자 ID") @RequestHeader("X-User-Id", required = false) userId: String?
    ): Mono<ConversationDetailResponse> {
        return conversationService.getConversation(id, getUserId(userId))
    }

    @Operation(
        summary = "메시지 페이지네이션 조회",
        description = """대화의 메시지를 커서 기반으로 페이지네이션하여 조회합니다.
            - 파라미터 없이 호출: 최근 메시지부터 limit개 반환
            - before: 해당 메시지 ID 이전의 메시지들 반환 (스크롤 업)
            - around: 해당 메시지 ID 기준 앞뒤 메시지 반환 (특정 위치로 이동)"""
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "대화를 찾을 수 없음")
    )
    @GetMapping("/{id}/messages")
    fun getMessages(
        @Parameter(description = "대화 ID") @PathVariable id: String,
        @Parameter(description = "사용자 ID") @RequestHeader("X-User-Id", required = false) userId: String?,
        @Parameter(description = "이 메시지 ID 이전 메시지 조회") @RequestParam(required = false) before: String?,
        @Parameter(description = "이 메시지 ID 기준 앞뒤 메시지 조회") @RequestParam(required = false) around: String?,
        @Parameter(description = "조회할 메시지 수 (기본값: 20, 최대: 100)") @RequestParam(defaultValue = "20") limit: Int
    ): Mono<MessagesPageResponse> {
        return conversationService.getMessages(id, getUserId(userId), before, around, limit)
    }

    @Operation(
        summary = "대화 제목 수정",
        description = "대화의 제목을 변경합니다."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "수정 성공"),
        ApiResponse(responseCode = "404", description = "대화를 찾을 수 없음")
    )
    @PatchMapping("/{id}/title")
    fun updateTitle(
        @Parameter(description = "대화 ID") @PathVariable id: String,
        @Parameter(description = "사용자 ID") @RequestHeader("X-User-Id", required = false) userId: String?,
        @RequestBody request: UpdateTitleRequest
    ): Mono<ConversationResponse> {
        return conversationService.updateTitle(id, getUserId(userId), request)
    }

    @Operation(
        summary = "대화 삭제",
        description = "대화와 모든 메시지를 삭제합니다."
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "삭제 성공"),
        ApiResponse(responseCode = "404", description = "대화를 찾을 수 없음")
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteConversation(
        @Parameter(description = "대화 ID") @PathVariable id: String,
        @Parameter(description = "사용자 ID") @RequestHeader("X-User-Id", required = false) userId: String?
    ): Mono<Void> {
        return conversationService.deleteConversation(id, getUserId(userId))
    }

    @Operation(
        summary = "채팅",
        description = """메시지 전송 시 대화를 자동 생성하는 ChatGPT/Claude 스타일 API입니다.
            - conversationId 없이 호출: 새 대화 자동 생성
            - conversationId 포함 호출: 기존 대화에 메시지 추가
            - 첫 메시지 기반으로 제목 자동 생성
            - SSE 스트리밍으로 실시간 응답 반환"""
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "전송 성공, SSE 스트림 반환"),
        ApiResponse(responseCode = "404", description = "대화를 찾을 수 없음 (conversationId 지정 시)")
    )
    @PostMapping("/chat", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun chat(
        @Parameter(description = "사용자 ID") @RequestHeader("X-User-Id", required = false) userId: String?,
        @RequestBody request: ChatRequest
    ): Flux<ChatResponse> {
        return conversationService.chat(getUserId(userId), request)
    }
}
