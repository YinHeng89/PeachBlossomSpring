package com.contacts.peachblossomspring.ui.contacts;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.contacts.peachblossomspring.R;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

/**
 * 联系人列表适配器。
 *
 * 只负责展示与交互分发，删除由外部监听器交给 ViewModel 处理，
 * 避免 Adapter 直接持有数据库并访问 Activity 视图。
 */
public class ContactsList extends ArrayAdapter<Contact> {

    /** 长按联系人后的删除请求回调 */
    public interface OnDeleteRequestListener {
        void onDeleteRequest(Contact contact);
    }

    private final Context context;
    private final List<Contact> data;
    private final OnDeleteRequestListener deleteListener;

    public ContactsList(Context context, List<Contact> data,
                        OnDeleteRequestListener deleteListener) {
        super(context, 0, data);
        this.context = context;
        this.data = data;
        this.deleteListener = deleteListener;

        final Collator collator = Collator.getInstance(Locale.CHINA);
        this.data.sort((c1, c2) -> collator.compare(c1.getName(), c2.getName()));
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(
                    R.layout.list_item_contact, parent, false);
        }

        Contact item = data.get(position);
        TextView nameTextView = convertView.findViewById(R.id.text_name);
        TextView phoneTextView = convertView.findViewById(R.id.text_phone);
        nameTextView.setText(item.getName());
        phoneTextView.setText(item.getPhone());

        convertView.setOnClickListener(v -> {
            Intent dialIntent = new Intent(Intent.ACTION_DIAL);
            dialIntent.setData(Uri.parse("tel:" + item.getPhone()));
            context.startActivity(dialIntent);
        });

        convertView.setOnLongClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setMessage(R.string.delete_contact_confirm)
                    .setPositiveButton(R.string.delete,
                            (dialog, which) -> deleteListener.onDeleteRequest(item))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        });

        return convertView;
    }
}
