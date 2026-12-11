package com.contacts.peachblossomspring.ui.collect;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.contacts.peachblossomspring.R;
import com.contacts.peachblossomspring.databinding.FragmentCollectBinding;

public class CollectFragment extends Fragment {

    private FragmentCollectBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        CollectViewModel collectViewModel =
                new ViewModelProvider(this).get(CollectViewModel.class);

        binding = FragmentCollectBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textCollect;
        collectViewModel.getTextResId().observe(getViewLifecycleOwner(),
                resId -> textView.setText(getString(resId)));
        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
