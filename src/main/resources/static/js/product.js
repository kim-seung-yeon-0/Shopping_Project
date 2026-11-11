/* 상품 상세: 하단 썸네일 클릭 시 대표 이미지 교체 */
(function () {
    var main = document.getElementById('productMainImage');
    if (!main) {
        return;
    }
    var thumbs = document.querySelectorAll('.product-thumb[data-full]');
    thumbs.forEach(function (thumb) {
        thumb.addEventListener('click', function () {
            var full = thumb.getAttribute('data-full');
            if (!full) {
                return;
            }
            main.setAttribute('src', full);
            thumbs.forEach(function (t) {
                t.classList.remove('is-active');
            });
            thumb.classList.add('is-active');
        });
    });
})();

/* 바로구매 */
async function buyNow(productId) {

    const quantityInput = document.getElementById('quantity');

    if (!quantityInput) {
        alert('상품 수량을 확인할 수 없습니다.');
        return;
    }

    const quantity = parseInt(quantityInput.value, 10);
    const maxStock = parseInt(quantityInput.max, 10);

    if (!Number.isInteger(quantity) || quantity < 1) {
        alert('구매 수량을 1개 이상 입력해주세요.');
        quantityInput.value = 1;
        return;
    }

    if (Number.isInteger(maxStock) && quantity > maxStock) {
        alert('재고가 부족합니다. 최대 구매 가능 수량은 '
            + maxStock + '개입니다.');
        quantityInput.value = maxStock;
        return;
    }

    try {

        const formData = new FormData();
        formData.append('productId', productId);

        const response = await fetch('/cart/check-allergy', {
            method: 'POST',
            body: formData
        });

        if (!response.ok) {
            const errorMessage = await response.text();
            alert(errorMessage || '알레르기 검사에 실패했습니다.');
            return;
        }

        const warning = await response.text();

        // 알레르기 경고가 있으면 사용자 확인
        if (warning && !confirm(
            warning + '\n그래도 구매하시겠습니까?'
        )) {
            return;
        }

        // 검사 완료 및 사용자 확인 후 주문서 이동
        location.href =
            `/orders/buy-now?productId=${productId}`
            + `&quantity=${quantity}`
            + '&allergyConfirmed=true';

    } catch (error) {

        console.error(error);
        alert('알레르기 검사 중 오류가 발생했습니다.');

    }
}
