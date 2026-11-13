package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;

/*
 * Controls the six code boxes from layout_otp_boxes.xml:
 * typing a digit jumps to the next box, Backspace on an empty box goes back.
 */
public class OtpInputHelper {

    private final EditText[] boxes;

    public OtpInputHelper(View otpLayout) {
        boxes = new EditText[]{
                otpLayout.findViewById(R.id.etDigit1),
                otpLayout.findViewById(R.id.etDigit2),
                otpLayout.findViewById(R.id.etDigit3),
                otpLayout.findViewById(R.id.etDigit4),
                otpLayout.findViewById(R.id.etDigit5),
                otpLayout.findViewById(R.id.etDigit6)
        };

        for (int i = 0; i < boxes.length; i++) {
            final int index = i;
            EditText box = boxes[i];
            box.setContentDescription(box.getContext().getString(R.string.cd_code_digit, i + 1));

            // move forward after a digit is typed
            box.addTextChangedListener(new FormUtils.SimpleTextWatcher() {
                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 1 && index < boxes.length - 1) {
                        boxes[index + 1].requestFocus();
                    }
                }
            });

            // move back on Backspace when the box is empty
            box.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN
                        && box.getText().length() == 0 && index > 0) {
                    boxes[index - 1].setText("");
                    boxes[index - 1].requestFocus();
                    return true;
                }
                return false;
            });
        }
    }

    public String getCode() {
        StringBuilder code = new StringBuilder();
        for (EditText box : boxes) {
            code.append(box.getText().toString().trim());
        }
        return code.toString();
    }

    public boolean isComplete() {
        return getCode().length() == boxes.length;
    }

    public void clear() {
        for (EditText box : boxes) {
            box.setText("");
        }
        focusFirst();
    }

    public void focusFirst() {
        boxes[0].requestFocus();
    }
}
