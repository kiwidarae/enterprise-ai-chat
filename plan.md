# ConversationService 테스트 계획

## 개요
- **대상**: `ConversationService`
- **방법론**: TDD (Red → Green → Refactor)
- **진행률**: 6/32 (19%)

---

## 1. getConversations - 대화 목록 조회

- [x] 사용자의 대화 목록을 반환한다
- [x] 대화가 없으면 빈 목록을 반환한다
- [x] updatedAt 기준 내림차순으로 정렬된다
- [x] 각 대화에 메시지 개수가 포함된다

## 2. getConversation - 대화 상세 조회

- [x] 대화 ID로 상세 정보를 반환한다
- [x] 대화에 포함된 메시지 목록을 반환한다
- [ ] 메시지는 createdAt 기준 오름차순으로 정렬된다
- [ ] 존재하지 않는 대화 ID면 NoSuchElementException을 던진다
- [ ] 다른 사용자의 대화는 조회할 수 없다

## 3. updateTitle - 제목 수정

- [ ] 대화 제목을 수정한다
- [ ] updatedAt이 갱신된다
- [ ] 수정된 대화 정보를 반환한다
- [ ] 존재하지 않는 대화 ID면 NoSuchElementException을 던진다
- [ ] 다른 사용자의 대화는 수정할 수 없다

## 4. deleteConversation - 대화 삭제

- [ ] 대화를 삭제한다
- [ ] 대화에 포함된 메시지도 함께 삭제된다
- [ ] 유효하지 않은 ObjectId면 빈 Mono를 반환한다
- [ ] 다른 사용자의 대화는 삭제할 수 없다

## 5. chat - 채팅

### 5.1 새 대화 생성
- [ ] conversationId가 null이면 새 대화를 생성한다
- [ ] 사용자 메시지를 저장한다
- [ ] 어시스턴트 응답을 스트리밍으로 반환한다
- [ ] 어시스턴트 메시지를 저장한다
- [ ] 새 대화의 제목을 자동 생성한다
- [ ] 마지막 청크에 done=true와 title을 포함한다

### 5.2 기존 대화 계속
- [ ] conversationId로 기존 대화를 찾는다
- [ ] 기존 대화에 메시지를 추가한다
- [ ] updatedAt이 갱신된다
- [ ] 존재하지 않는 대화 ID면 NoSuchElementException을 던진다

## 6. getMessages - 메시지 페이지네이션

### 6.1 기본 조회
- [ ] 최근 메시지를 limit 개수만큼 반환한다
- [ ] limit은 1~100 사이로 제한된다
- [ ] 더 많은 메시지가 있으면 hasMore=true를 반환한다

### 6.2 before 커서
- [ ] before 커서 이전 메시지를 반환한다
- [ ] 유효하지 않은 커서면 빈 목록을 반환한다
- [ ] 다른 대화의 메시지 ID면 빈 목록을 반환한다

### 6.3 around 커서
- [ ] 특정 메시지 기준 앞뒤 메시지를 반환한다
- [ ] 유효하지 않은 커서면 최근 메시지를 반환한다
- [ ] 다른 대화의 메시지 ID면 최근 메시지를 반환한다

---

## 완료된 테스트

1. ✅ `getConversations should return user conversations` - 사용자의 대화 목록을 반환한다
2. ✅ `getConversations should return empty list when no conversations exist` - 대화가 없으면 빈 목록을 반환한다
3. ✅ `getConversations should return conversations ordered by updatedAt desc` - updatedAt 기준 내림차순으로 정렬된다
4. ✅ `getConversations should include message count for each conversation` - 각 대화에 메시지 개수가 포함된다
5. ✅ `getConversation should return conversation detail by id` - 대화 ID로 상세 정보를 반환한다
6. ✅ `getConversation should return messages list` - 대화에 포함된 메시지 목록을 반환한다
