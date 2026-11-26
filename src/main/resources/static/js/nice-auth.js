function openNiceAuth() {
    var authUrl = document.getElementById('authUrl').value;

    if (!authUrl) {
        alert('인증 URL을 가져올 수 없습니다. 페이지를 새로고침 해주세요.');
        return;
    }

    var width = 500;
    var height = 700;
    var left = (screen.width - width) / 2;
    var top = (screen.height - height) / 2;

    var popup = window.open(
        authUrl,
        'niceAuth',
        'width=' + width + ',height=' + height + ',left=' + left + ',top=' + top +
        ',toolbar=no,menubar=no,scrollbars=yes,resizable=no'
    );

    if (!popup || popup.closed || typeof popup.closed === 'undefined') {
        alert('팝업이 차단되었습니다. 팝업 차단을 해제한 후 다시 시도해주세요.');
    }
}
