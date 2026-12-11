package com.contacts.peachblossomspring.ui.about;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.contacts.peachblossomspring.R;

public class AboutViewModel extends ViewModel {

    private final MutableLiveData<Integer> textResId = new MutableLiveData<>();

    public AboutViewModel() {
        textResId.setValue(R.string.about_version);
    }

    /** 返回字符串资源 ID，由 Fragment 用 getString 解析 */
    public LiveData<Integer> getTextResId() {
        return textResId;
    }
}
