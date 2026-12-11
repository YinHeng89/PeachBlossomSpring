package com.contacts.peachblossomspring.ui.contacts;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.contacts.peachblossomspring.R;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 联系人列表页。
 *
 * 数据来自与 MainActivity 共享的 ContactsViewModel，配置变更（旋转屏幕、导入完成）
 * 后由 LiveData 自动刷新，不再重建 Activity。
 */
public class HomeFragment extends Fragment {

    private ContactsViewModel viewModel;
    private ContactsList adapter;
    private final List<Contact> contacts = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        ListView listView = view.findViewById(R.id.select_dialog_listview);
        ImageView defaultImage = view.findViewById(R.id.default_image);

        viewModel = new ViewModelProvider(requireActivity()).get(ContactsViewModel.class);
        adapter = new ContactsList(requireContext(), contacts,
                contact -> viewModel.deleteContact(contact));
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((AdapterView<?> parent, View itemView,
                                         int position, long id) -> {
            if (position < 0 || position >= contacts.size()) {
                return;
            }
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + contacts.get(position).getPhone()));
            startActivity(intent);
        });

        viewModel.getContacts().observe(getViewLifecycleOwner(), list -> {
            contacts.clear();
            if (list != null) {
                List<Contact> sorted = new ArrayList<>(list);
                Collator collator = Collator.getInstance(Locale.CHINA);
                sorted.sort((c1, c2) -> collator.compare(c1.getName(), c2.getName()));
                contacts.addAll(sorted);
            }
            adapter.notifyDataSetChanged();
            defaultImage.setVisibility(contacts.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }
}
