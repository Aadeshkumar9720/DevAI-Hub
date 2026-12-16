
import { useCallback } from "react";
import { useSearchParams } from "react-router-dom";

// ==========================================
// READ ENUM PARAMETER
// ==========================================

export function readEnumParam(
    params,
    key,
    allowedValues,
    defaultValue
) {
    const values = params.getAll(key);

    if (values.length !== 1) {
        return defaultValue;
    }

    const value = values[0];

    return allowedValues.includes(value)
        ? value
        : defaultValue;
}

// ==========================================
// READ POSITIVE INTEGER PARAMETER
// ==========================================

export function readIdParam(
    params,
    key,
    defaultValue = null
) {
    const values = params.getAll(key);

    if (values.length !== 1) {
        return defaultValue;
    }

    const raw = values[0];

    if (!/^[1-9]\d*$/.test(raw)) {
        return defaultValue;
    }

    const value = Number(raw);

    return Number.isSafeInteger(value)
        ? value
        : defaultValue;
}

// ==========================================
// READ TEXT PARAMETER
// ==========================================

export function readTextParam(
    params,
    key,
    defaultValue = "",
    maxLength = 500
) {
    const values = params.getAll(key);

    if (values.length !== 1) {
        return defaultValue;
    }

    const value = values[0];

    if (
        value.length > maxLength ||
        /[\u0000-\u001F\u007F]/.test(value)
    ) {
        return defaultValue;
    }

    return value;
}

// ==========================================
// UPDATE QUERY PARAMETERS
// ==========================================

export function updateQueryParams(
    currentParams,
    updates
) {
    const nextParams = new URLSearchParams(
        currentParams
    );

    for (const [key, value] of Object.entries(updates)) {

        if (
            value === null ||
            value === undefined ||
            value === ""
        ) {
            nextParams.delete(key);
        } else {
            nextParams.set(
                key,
                String(value)
            );
        }
    }

    return nextParams;
}

// ==========================================
// REUSABLE NAVIGATION HOOK
// ==========================================

export function useQueryNavigation() {

    const [params, setSearchParams] =
        useSearchParams();

    const updateParams = useCallback(
        (updates, options = {}) => {

            const nextParams = updateQueryParams(
                params,
                updates
            );

            if (
                nextParams.toString() ===
                params.toString()
            ) {
                return;
            }

            setSearchParams(
                nextParams,
                {
                    replace: options.replace ?? false
                }
            );
        },
        [params, setSearchParams]
    );

    return {
        params,
        updateParams
    };
}
