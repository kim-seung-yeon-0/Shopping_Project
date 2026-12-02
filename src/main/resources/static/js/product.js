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

// ==========================================================================
//  React 알레르기 경고 모달 연동 (장바구니 담기 & 바로구매)
//  - 기존 위쪽 코드와 분리하여 아래쪽에 배치
// ==========================================================================

function openAllergyWarningModal(options) {
    if (typeof window.showReactAllergyModal === 'function') {
        return window.showReactAllergyModal(options);
    }

    // React 모달이 아직 마운트되지 않은 경우 fallback
    const confirmed = window.confirm(
        (options.message || '알레르기 주의가 필요한 상품입니다.') + '\n그래도 진행하시겠습니까?'
    );
    return Promise.resolve(confirmed);
}

async function confirmAllergyForProduct(productId, options = {}) {
    const formData = new FormData();
    formData.append('productId', productId);

    const checkResponse = await fetch('/cart/check-allergy', {
        method: 'POST',
        body: formData
    });

    if (checkResponse.status === 401) {
        location.href = '/login';
        return null;
    }

    if (!checkResponse.ok) {
        const errorMessage = await checkResponse.text();
        alert(errorMessage || '알레르기 검사에 실패했습니다.');
        return null;
    }

    const warning = await checkResponse.text();

    if (warning && warning.trim() !== '') {
        return await openAllergyWarningModal({
            message: warning,
            allergens: options.allergens || []
        });
    }

    return true;
}

/* 장바구니 담기 (React 모달 연동) */
async function addToCartWithAllergyModal(productId, options = {}) {
    const quantityInput = document.getElementById('quantity');
    const quantity = options.quantity
        ? parseInt(options.quantity, 10)
        : (quantityInput ? parseInt(quantityInput.value, 10) : 1);
    const maxStock = quantityInput ? parseInt(quantityInput.max, 10) : NaN;

    if (!Number.isInteger(quantity) || quantity < 1) {
        alert('구매 수량을 1개 이상 입력해주세요.');
        if (quantityInput) {
            quantityInput.value = 1;
        }
        return;
    }

    if (Number.isInteger(maxStock) && quantity > maxStock) {
        alert('재고가 부족합니다. 최대 구매 가능 수량은 ' + maxStock + '개입니다.');
        if (quantityInput) {
            quantityInput.value = maxStock;
        }
        return;
    }

    try {
        const confirmed = await confirmAllergyForProduct(productId, options);
        if (confirmed !== true) {
            return;
        }

        const cartResponse = await fetch('/api/cart/items', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            credentials: 'include',
            body: JSON.stringify({
                productId: productId,
                quantity: quantity,
                force: true
            })
        });

        if (cartResponse.status === 401) {
            location.href = '/login';
            return;
        }

        const result = await cartResponse.json().catch(() => ({}));

        if (!cartResponse.ok) {
            alert(result.message || '장바구니 담기에 실패했습니다.');
            return;
        }

        const msg = result.message || '장바구니에 담겼습니다.';
        if (window.confirm(msg + '\n장바구니로 이동하시겠습니까?')) {
            location.href = '/cart';
        }
    } catch (error) {
        console.error(error);
        alert('장바구니 처리 중 오류가 발생했습니다.');
    }
}

/* 바로구매 (React 모달 연동) */
async function buyNow(productId, options = {}) {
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
        const confirmed = await confirmAllergyForProduct(productId, options);
        if (confirmed !== true) {
            return;
        }

        location.href =
            `/orders/buy-now?productId=${productId}`
            + `&quantity=${quantity}`
            + '&allergyConfirmed=true';
    } catch (error) {
        console.error(error);
        alert('알레르기 검사 중 오류가 발생했습니다.');
    }
}