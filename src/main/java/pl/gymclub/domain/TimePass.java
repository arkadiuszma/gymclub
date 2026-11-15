package pl.gymclub.domain;

public class TimePass extends Pass {

    public TimePass(PassId id, MemberId memberId, ValidityPeriod validity) {
        super(id, memberId, validity);
    }

    public void extendByDays(long days) {
        replaceValidity(validity().extendByDays(days));
    }
}
