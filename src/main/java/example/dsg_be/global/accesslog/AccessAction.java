package example.dsg_be.global.accesslog;

/**
 * 요청 주소를 접속기록의 "수행 업무"로 바꿈
 */
public final class AccessAction {
    private AccessAction() {
    }

    public static String describe(String method, String uri) {
        String key = method + " " + uri.replaceAll("/\\d+$", "/{id}");
        return switch (key) {
            case "POST /main/login" -> "로그인";
            case "POST /main/refresh" -> "로그인 연장(토큰 재발급)";
            case "POST /main/apply" -> "급식 신청";
            case "GET /main/apply" -> "급식 신청 목록 조회";
            case "DELETE /main/apply/{id}" -> "급식 신청 취소";
            case "GET /admin/apply" -> "급식 신청 현황 조회(관리자)";
            case "GET /admin/apply/excel/monthly" -> "월별 신청 현황 엑셀 다운로드";
            case "GET /admin/apply/excel/summary" -> "신청 집계 엑셀 다운로드";
            case "GET /admin/teacher" -> "교직원 목록 조회";
            case "POST /admin/teacher" -> "교직원 등록";
            case "DELETE /admin/teacher/{id}" -> "교직원 삭제";
            case "GET /admin/teacher/excel" -> "교직원 명단 엑셀 다운로드";
            case "POST /admin/teacher/excel" -> "교직원 명단 엑셀 업로드(등록)";
            case "PUT /admin/teacher/excel" -> "교직원 명단 엑셀 업로드(수정)";
            default -> "기타 요청";
        };
    }
}
