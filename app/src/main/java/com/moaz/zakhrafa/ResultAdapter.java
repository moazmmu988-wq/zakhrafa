package com.moaz.zakhrafa;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ResultAdapter extends RecyclerView.Adapter<ResultAdapter.VH> {

    public interface Listener {
        void onCopy(String text, View anchor);
    }

    private final List<StyleResult> items = new ArrayList<>();
    private final Listener listener;

    public ResultAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<StyleResult> next) {
        items.clear();
        items.addAll(next);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_result, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        StyleResult item = items.get(position);
        holder.label.setText(item.label);
        holder.value.setText(item.text);
        holder.copy.setOnClickListener(v -> listener.onCopy(item.text, v));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView label;
        final TextView value;
        final View copy;

        VH(View v) {
            super(v);
            label = v.findViewById(R.id.label);
            value = v.findViewById(R.id.value);
            copy = v.findViewById(R.id.copy);
        }
    }
}
