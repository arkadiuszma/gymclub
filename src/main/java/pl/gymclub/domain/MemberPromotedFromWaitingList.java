package pl.gymclub.domain;

import java.time.LocalDateTime;

public record MemberPromotedFromWaitingList(
        ClassSessionId sessionId, String className, MemberId memberId, LocalDateTime classStart)
        implements IDomainEvent {}
