import React from "react";
import { createRoot } from "react-dom/client";
import AllergyWarningModal from "./components/AllergyWarningModal";

const ROOT_ID = "allergy-modal-root";

let container = document.getElementById(ROOT_ID);
if (!container) {
    container = document.createElement("div");
    container.id = ROOT_ID;
    document.body.appendChild(container);
}

const root = createRoot(container);
let currentResolve = null;

function closeModal(result) {
    const resolve = currentResolve;
    currentResolve = null;
    renderModal({ open: false });
    if (typeof resolve === "function") {
        resolve(result);
    }
}

function renderModal(props = {}) {
    root.render(
        <AllergyWarningModal
            open={Boolean(props.open)}
            message={props.message || ""}
            allergens={Array.isArray(props.allergens) ? props.allergens : []}
            onConfirm={() => closeModal(true)}
            onCancel={() => closeModal(false)}
        />
    );
}

// 초기 비활성 상태 렌더링
renderModal({ open: false });

// product.js에서 호출하는 전역 브릿지 함수
window.showReactAllergyModal = function showReactAllergyModal(options = {}) {
    if (typeof currentResolve === "function") {
        currentResolve(false);
        currentResolve = null;
    }

    return new Promise((resolve) => {
        currentResolve = resolve;
        renderModal({
            open: true,
            message: options.message || "",
            allergens: options.allergens || [],
        });
    });
};