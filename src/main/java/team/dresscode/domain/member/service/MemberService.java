package team.dresscode.domain.member.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import team.dresscode.common.ApiException;
import team.dresscode.common.ErrorCode;
import team.dresscode.domain.hall.service.HallService;
import team.dresscode.domain.member.repository.UserRepository;

@Service
public class MemberService {
    private static final int MAX_NICKNAME_LENGTH = 20;

    private final UserRepository users;
    private final HallService halls;

    MemberService(UserRepository users, HallService halls) {
        this.users = users;
        this.halls = halls;
    }

    public UserRepository.Profile profile(long userId) {
        return users.findProfile(userId);
    }

    /** null인 값은 그대로 둔다. */
    @Transactional
    public UserRepository.Profile update(long userId, String nickname, Boolean terminologyEnabled) {
        var trimmed = nickname == null ? null : nickname.strip();
        if (trimmed != null
                && (trimmed.isEmpty() || trimmed.codePointCount(0, trimmed.length()) > MAX_NICKNAME_LENGTH)) {
            throw new ApiException(ErrorCode.COMMON400);
        }
        users.update(userId, trimmed, terminologyEnabled);
        return users.findProfile(userId);
    }

    /** 내 정보와 로그인 응답이 함께 쓴다. 기본 시안의 생성 결과를 저장하게 되면 여기서 조회한다. */
    public boolean hasBaseDesign(long userId) {
        return false;
    }

    public boolean hasHall(long userId) {
        return halls.find(userId).isPresent();
    }
}
