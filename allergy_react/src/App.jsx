import React, { useState } from "react";
import AllergyWarningModal from "./components/AllergyWarningModal";

export default function App() {
  // 모달 열림/닫힘 상태
  const [modalOpen, setModalOpen] = useState(false);
  // 백엔드(또는 테스트)에서 받은 경고 메시지와 성분 목록
  const [warningInfo, setWarningInfo] = useState({
    message: "",
    allergens: [],
  });
  // 사용자가 처음 시도했던 장바구니 요청 데이터 임시 저장
  const [pendingItem, setPendingItem] = useState(null);
  // 결과 확인용 상태 메시지
  const [statusLog, setStatusLog] = useState("대기 중...");

  // 장바구니 담기 요청 함수 (force 기본값은 false)
  const handleAddToCart = async (item, force = false) => {
    setStatusLog(`서버로 요청 전송 중... (상품ID: ${item.productId}, force: ${force})`);

    try {
      const response = await fetch("/api/cart/items", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        // Spring Security 세션 쿠키를 함께 보내기 위해 필수
        credentials: "include",
        body: JSON.stringify({
          productId: item.productId,
          quantity: item.quantity,
          force: force,
        }),
      });

      if (!response.ok) {
        throw new Error(`서버 응답 오류: ${response.status}`);
      }

      const data = await response.json();

      if (data.needConfirm) {
        setPendingItem(item);
        setWarningInfo({
          message: data.message,
          allergens: data.allergens || [],
        });
        setModalOpen(true);
        setStatusLog("알레르기 경고 감지 -> 모달 표시");
        return;
      }

      setStatusLog(`완료: ${data.message}`);
    } catch (error) {
      console.error(error);
      setStatusLog(`에러 발생: ${error.message}`);
    }
  };

  // 모달에서 '그래도 진행하기' 클릭 시
  const handleConfirmForce = () => {
    setModalOpen(false);
    if (pendingItem) {
      handleAddToCart(pendingItem, true); // force: true로 재요청
      setPendingItem(null);
    }
  };

  // 모달에서 '취소' 또는 바깥 영역 클릭 시
  const handleCancel = () => {
    setModalOpen(false);
    setPendingItem(null);
    setStatusLog("사용자가 담기를 취소했습니다.");
  };

  return (
      <div style={{ padding: "40px", fontFamily: "sans-serif" }}>
        <h2>장바구니 알레르기 검증 테스트</h2>

        <div style={{ display: "flex", gap: "12px", marginBottom: "20px" }}>
          <button
              type="button"
              onClick={() => handleAddToCart({ productId: 28 , quantity: 1, hasAllergyRisk: true })}
          >
            알레르기 유발 상품 담기
          </button>

          <button
              type="button"
              onClick={() => handleAddToCart({ productId: 1, quantity: 1, hasAllergyRisk: false })}
          >
            일반 안전 상품 담기
          </button>
        </div>

        <p>
          <strong>상태 로그:</strong> {statusLog}
        </p>

        <AllergyWarningModal
            open={modalOpen}
            message={warningInfo.message}
            allergens={warningInfo.allergens}
            onConfirm={handleConfirmForce}
            onCancel={handleCancel}
        />
      </div>
  );
}