package com.contacts.peachblossomspring.ui.collect;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.contacts.peachblossomspring.R;

public class CollectViewModel extends ViewModel {

    private final MutableLiveData<Integer> textResId = new MutableLiveData<>();

    public CollectViewModel() {
        textResId.setValue(R.string.collect_placeholder);
    }

    /** 返回字符串资源 ID，由 Fragment 用 getString 解析，便于本地化 */
    public LiveData<Integer> getTextResId() {
        return textResId;
    }
}
