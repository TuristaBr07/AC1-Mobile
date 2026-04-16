package com.example.gerenciadordespesas;

import androidx.appcompat.app.AppCompatActivity;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    EditText edtDescricao, edtValor, edtData;
    Spinner spnCategoria, spnFormaPagamento, spnFiltroCategoria;
    CheckBox chkPaga;
    Button btnSalvar;
    ListView listViewDespesas;

    BancoHelper databaseHelper;
    ArrayAdapter<String> adapter;
    ArrayList<String> listaDespesas;
    ArrayList<Integer> listaIds;

    int despesaIdSelecionada = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        try {
            edtDescricao = findViewById(R.id.edtDescricao);
            edtValor = findViewById(R.id.edtValor);
            edtData = findViewById(R.id.edtData);
            spnCategoria = findViewById(R.id.spnCategoria);
            spnFormaPagamento = findViewById(R.id.spnFormaPagamento);
            spnFiltroCategoria = findViewById(R.id.spnFiltroCategoria);
            chkPaga = findViewById(R.id.chkPaga);
            btnSalvar = findViewById(R.id.btnSalvar);
            listViewDespesas = findViewById(R.id.listViewDespesas);

            databaseHelper = new BancoHelper(this);

            btnSalvar.setOnClickListener(v -> salvarOuAtualizar());

            spnFiltroCategoria.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    carregarDespesas();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });

            listViewDespesas.setOnItemClickListener((parent, view, position, id) -> {
                int despesaId = listaIds.get(position);
                despesaIdSelecionada = despesaId;

                String[] partes = listaDespesas.get(position).split(" - ");

                edtDescricao.setText(partes[1]);
                definirSpinner(spnCategoria, partes[2]);
                edtValor.setText(partes[3]);
                edtData.setText(partes[4]);

                if (partes[5].equals("Dinheiro") || partes[5].equals("Pix") || partes[5].equals("Débito") || partes[5].equals("Crédito")) {
                    definirSpinner(spnFormaPagamento, partes[5]);
                }

                if (partes[6].equals(getString(R.string.texto_status_paga))) {
                    chkPaga.setChecked(true);
                } else {
                    chkPaga.setChecked(false);
                }

                btnSalvar.setText(getString(R.string.texto_atualizar));
            });

            listViewDespesas.setOnItemLongClickListener((adapterView, view, pos, l) -> {
                int idDespesa = listaIds.get(pos);

                android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(MainActivity.this);
                builder.setTitle(getString(R.string.titulo_opcao_excluir));
                builder.setMessage(getString(R.string.msg_confirmar_exclusao));
                builder.setPositiveButton(getString(R.string.texto_excluir), (dialog, which) -> {
                    int deletado = databaseHelper.excluirDespesa(idDespesa);
                    if (deletado > 0) {
                        Toast.makeText(MainActivity.this, getString(R.string.msg_despesa_excluida), Toast.LENGTH_SHORT).show();
                        limparCampos();
                        carregarDespesas();
                    }
                });
                builder.setNegativeButton(getString(R.string.texto_cancelar), null);
                builder.show();

                return true;
            });

            carregarDespesas();

        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void salvarOuAtualizar() {
        String descricao = edtDescricao.getText().toString();
        String categoria = spnCategoria.getSelectedItem().toString();
        String valor = edtValor.getText().toString();
        String data = edtData.getText().toString();
        String formaPagamento = spnFormaPagamento.getSelectedItem().toString();
        int status = chkPaga.isChecked() ? 1 : 0;

        if (descricao.isEmpty() || categoria.equals("Selecione a categoria") || valor.isEmpty() || data.isEmpty()) {
            Toast.makeText(this, getString(R.string.msg_campos_obrigatorios), Toast.LENGTH_SHORT).show();
            return;
        }

        if (despesaIdSelecionada == -1) {
            long resultado = databaseHelper.inserirDespesa(descricao, categoria, valor, data, formaPagamento, status);
            if (resultado != -1) {
                Toast.makeText(this, getString(R.string.msg_despesa_salva), Toast.LENGTH_SHORT).show();
                limparCampos();
                carregarDespesas();
            } else {
                Toast.makeText(this, getString(R.string.msg_erro_salvar), Toast.LENGTH_SHORT).show();
            }
        } else {
            int resultado = databaseHelper.atualizarDespesa(despesaIdSelecionada, descricao, categoria, valor, data, formaPagamento, status);
            if (resultado > 0) {
                Toast.makeText(this, getString(R.string.msg_despesa_atualizada), Toast.LENGTH_SHORT).show();
                limparCampos();
                carregarDespesas();
            } else {
                Toast.makeText(this, getString(R.string.msg_erro_atualizar), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void carregarDespesas() {
        Cursor cursor;
        String filtroSelecionado = spnFiltroCategoria.getSelectedItem().toString();

        if (filtroSelecionado.equals("Todas")) {
            cursor = databaseHelper.listarDespesas();
        } else {
            cursor = databaseHelper.listarDespesasPorCategoria(filtroSelecionado);
        }

        listaDespesas = new ArrayList<>();
        listaIds = new ArrayList<>();

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                String descricao = cursor.getString(1);
                String categoria = cursor.getString(2);
                String valor = cursor.getString(3);
                String data = cursor.getString(4);
                String formaPagamento = cursor.getString(5);
                int status = cursor.getInt(6);

                String textoStatus;
                if (status == 1) {
                    textoStatus = getString(R.string.texto_status_paga);
                } else {
                    textoStatus = getString(R.string.texto_status_pendente);
                }

                listaDespesas.add(id + " - " + descricao + " - " + categoria + " - " + valor + " - " + data + " - " + formaPagamento + " - " + textoStatus);
                listaIds.add(id);
            } while (cursor.moveToNext());
        }

        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaDespesas);
        listViewDespesas.setAdapter(adapter);
    }

    private void limparCampos() {
        edtDescricao.setText("");
        edtValor.setText("");
        edtData.setText("");
        spnCategoria.setSelection(0);
        spnFormaPagamento.setSelection(0);
        chkPaga.setChecked(false);
        btnSalvar.setText(getString(R.string.texto_salvar));
        despesaIdSelecionada = -1;
    }

    private void definirSpinner(Spinner spinner, String valor) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equals(valor)) {
                spinner.setSelection(i);
                break;
            }
        }
    }
}